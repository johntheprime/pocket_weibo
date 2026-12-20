package com.pocketweibo.ui.screens.detail

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.data.local.AppDatabase
import com.pocketweibo.data.local.entity.CommentEntity
import com.pocketweibo.data.local.entity.PostEntity
import com.pocketweibo.data.repository.WeiboRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        ctx = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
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

    @Test
    fun commentsStartUnloadedUntilFirstRoomEmission() = runBlocking {
        val postId = repo.insertPost(PostEntity(identityId = null, content = "hello"))
        repo.insertComment(CommentEntity(postId = postId, identityId = null, content = "first comment"))
        val vm = createViewModel()

        // Must be null, not emptyList(): UI relies on this to avoid flashing the empty state.
        assertNull(vm.comments.value)
        assertNull(vm.post.value)

        vm.loadPost(postId)
        val comments = withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertEquals(listOf("first comment"), comments.map { it.content })
        assertNotNull(vm.post.value)
        assertEquals(postId, vm.post.value?.id)
        assertEquals(postId, vm.commentsPostId.value)
    }

    @Test
    fun staleEmptyCommentsFromPreviousPostAreHiddenForNewPost() = runBlocking {
        val emptyPost = repo.insertPost(PostEntity(identityId = null, content = "no comments"))
        val commentedPost = repo.insertPost(PostEntity(identityId = null, content = "has comment"))
        repo.insertComment(CommentEntity(postId = commentedPost, identityId = null, content = "kept"))
        val vm = createViewModel()

        vm.loadPost(emptyPost)
        withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertEquals(emptyPost, vm.commentsPostId.value)
        assertTrue(vm.comments.value!!.isEmpty())

        // Opening the commented post composes one frame before LaunchedEffect calls
        // loadPost(commentedPost). The cached empty list belongs to emptyPost and must not be
        // treated as the new post's comments (which would flash the no-comment hint).
        val beforeLoad = commentsForRequestedPost(
            commentedPost,
            vm.commentsPostId.value,
            vm.comments.value
        )
        assertNull(beforeLoad)

        vm.loadPost(commentedPost)
        assertNull(vm.comments.value)
        assertNull(vm.commentsPostId.value)
        val loaded = withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertEquals(listOf("kept"), loaded.map { it.content })
        assertEquals(commentedPost, vm.commentsPostId.value)
        assertFalse(
            commentsForRequestedPost(commentedPost, vm.commentsPostId.value, vm.comments.value)
                .isNullOrEmpty()
        )
    }

    @Test
    fun switchingPostClearsStaleRowsBeforeNewPostEmits() = runBlocking {
        val postA = repo.insertPost(PostEntity(identityId = null, content = "post A"))
        repo.insertComment(CommentEntity(postId = postA, identityId = null, content = "old comment"))
        val postB = repo.insertPost(PostEntity(identityId = null, content = "post B"))
        val vm = createViewModel()

        vm.loadPost(postA)
        val first = withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertEquals(1, first.size)
        assertNotNull(vm.post.value)

        vm.loadPost(postB)
        assertNull(vm.comments.value)
        assertNull(vm.post.value)

        val second = withTimeout(5_000) { vm.comments.filterNotNull().first() }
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
        val loaded = withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertEquals(listOf("kept"), loaded.map { it.content })

        vm.loadPost(postId)
        // Same post: keep the cached rows immediately instead of blanking the comments section.
        assertEquals(loaded, vm.comments.value)
        assertEquals(postId, vm.post.value?.id)
    }
}
