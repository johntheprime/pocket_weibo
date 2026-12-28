package com.pocketweibo.ui.screens.detail

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.data.local.AppDatabase
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.local.entity.CommentEntity
import com.pocketweibo.data.local.entity.PostEntity
import com.pocketweibo.data.repository.WeiboRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * F-122 regression coverage: comments use a null "not loaded yet" sentinel so opening the detail
 * screen cannot render the empty-comments card before Room emits; switching posts drops the old
 * post's cached rows while reloading the same post keeps them (no blank flash).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class PostDetailViewModelTest {

    private lateinit var ctx: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: WeiboRepository
    private lateinit var store: ViewModelStore
    private lateinit var queryExecutor: ExecutorService

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        ctx = ApplicationProvider.getApplicationContext()
        // Use a per-test query executor we can drain in tearDown, so Room flow continuations
        // never resume on a background thread while Dispatchers.Main is being reset.
        queryExecutor = Executors.newSingleThreadExecutor()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(queryExecutor)
            .build()
        repo = WeiboRepository(
            db, db.identityDao(), db.identityScheduleDao(), db.postDao(), db.commentDao(),
            db.postReminderDao(), db.postReminderFiringDao(), db.topicDao(), ctx
        )
        store = ViewModelStore()
    }

    @After
    fun tearDown() {
        store.clear()
        db.close()
        queryExecutor.shutdown()
        queryExecutor.awaitTermination(5, TimeUnit.SECONDS)
        Dispatchers.resetMain()
    }

    private fun createViewModel(): PostDetailViewModel {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
        return ViewModelProvider(owner, PostDetailViewModel.Factory(repo))[
            PostDetailViewModel::class.java
        ]
    }

    private suspend fun PostDetailViewModel.awaitCommentsFor(
        postId: Long
    ): List<CommentWithIdentity> = withTimeout(5_000) {
        commentsState
            .filter { it.postId == postId && it.comments != null }
            .first()
            .comments!!
    }

    private suspend fun PostDetailViewModel.awaitPost(postId: Long): PostWithIdentity =
        withTimeout(5_000) {
            post.filterNotNull().first { it.id == postId }
        }

    @Test
    fun commentsStartUnloadedUntilFirstRoomEmission() = runBlocking {
        val postId = repo.insertPost(PostEntity(identityId = null, content = "hello"))
        repo.insertComment(CommentEntity(postId = postId, identityId = null, content = "first comment"))
        val vm = createViewModel()

        // Must be null, not emptyList(): UI relies on this to avoid flashing the empty state.
        assertNull(vm.commentsState.value.comments)
        assertNull(vm.commentsState.value.postId)
        assertNull(vm.post.value)

        vm.loadPost(postId)
        val comments = vm.awaitCommentsFor(postId)
        assertEquals(listOf("first comment"), comments.map { it.content })
        // Post and comments collect from separate Room flows; await both instead of assuming
        // comments finishing implies the post query already emitted.
        assertEquals(postId, vm.awaitPost(postId).id)
        assertEquals(postId, vm.commentsState.value.postId)
    }

    @Test
    fun staleEmptyCommentsFromPreviousPostAreHiddenForNewPost() = runBlocking {
        val emptyPost = repo.insertPost(PostEntity(identityId = null, content = "no comments"))
        val commentedPost = repo.insertPost(PostEntity(identityId = null, content = "has comment"))
        repo.insertComment(CommentEntity(postId = commentedPost, identityId = null, content = "kept"))
        val vm = createViewModel()

        vm.loadPost(emptyPost)
        val emptyComments = vm.awaitCommentsFor(emptyPost)
        assertEquals(emptyPost, vm.commentsState.value.postId)
        assertTrue(emptyComments.isEmpty())

        // Opening the commented post composes one frame before LaunchedEffect calls
        // loadPost(commentedPost). The cached empty list belongs to emptyPost and must not be
        // treated as the new post's comments (which would flash the no-comment hint).
        val beforeLoad = commentsForRequestedPost(commentedPost, vm.commentsState.value)
        assertNull(beforeLoad)

        vm.loadPost(commentedPost)
        // Immediately after the switch the cached rows for emptyPost must never resolve for the
        // new post; at most the newly loaded rows may already be visible.
        val during = commentsForRequestedPost(commentedPost, vm.commentsState.value)
        assertTrue(during == null || during.map { it.content } == listOf("kept"))
        val loaded = vm.awaitCommentsFor(commentedPost)
        assertEquals(listOf("kept"), loaded.map { it.content })
        assertEquals(commentedPost, vm.commentsState.value.postId)
        assertFalse(
            commentsForRequestedPost(commentedPost, vm.commentsState.value).isNullOrEmpty()
        )
    }

    @Test
    fun switchingPostClearsStaleRowsBeforeNewPostEmits() = runBlocking {
        val postA = repo.insertPost(PostEntity(identityId = null, content = "post A"))
        repo.insertComment(CommentEntity(postId = postA, identityId = null, content = "old comment"))
        val postB = repo.insertPost(PostEntity(identityId = null, content = "post B"))
        val vm = createViewModel()

        vm.loadPost(postA)
        val first = vm.awaitCommentsFor(postA)
        assertEquals(1, first.size)
        assertEquals(postA, vm.awaitPost(postA).id)

        vm.loadPost(postB)
        // The previous post's comments/post must not stay attached to the new request. On an
        // unconfined test dispatcher the new post's real rows may already have loaded, so accept
        // null (pending) or post B's own empty comments, but never post A's rows.
        val during = commentsForRequestedPost(postB, vm.commentsState.value)
        assertTrue(during == null || during.isEmpty())
        assertTrue(vm.post.value == null || vm.post.value?.id == postB)

        val second = vm.awaitCommentsFor(postB)
        assertTrue(second.isEmpty())
        val post = withTimeout(5_000) {
            vm.post.filterNotNull().first { it.id == postB }
        }
        assertEquals(postB, post.id)
    }

    @Test
    fun reloadingSamePostKeepsLoadedCommentsVisible() = runBlocking {
        val postId = repo.insertPost(PostEntity(identityId = null, content = "hello"))
        repo.insertComment(CommentEntity(postId = postId, identityId = null, content = "kept"))
        val vm = createViewModel()

        vm.loadPost(postId)
        val loaded = vm.awaitCommentsFor(postId)
        assertEquals(listOf("kept"), loaded.map { it.content })
        assertEquals(postId, vm.awaitPost(postId).id)

        vm.loadPost(postId)
        // Same post: keep the cached rows immediately instead of blanking the comments section.
        assertEquals(loaded, vm.commentsState.value.comments)
        assertEquals(postId, vm.commentsState.value.postId)
        assertEquals(postId, vm.post.value?.id)
    }
}
