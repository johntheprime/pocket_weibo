package com.pocketweibo.ui.screens.home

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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Home comment sheet regression coverage: comments use a null "not loaded yet" sentinel so
 * tapping the comment button on a post with comments cannot flash the empty-comments card
 * (or a 0 count pill) before Room emits; switching/closing drops the previous rows.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class HomeViewModelTest {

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

    private fun createViewModel(): HomeViewModel {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
        return ViewModelProvider(owner, HomeViewModel.Factory(repo))[
            HomeViewModel::class.java
        ]
    }

    @Test
    fun openCommentsStartsUnloadedUntilFirstRoomEmission() = runBlocking {
        val postId = repo.insertPost(PostEntity(identityId = null, content = "hello"))
        repo.insertComment(CommentEntity(postId = postId, identityId = null, content = "first comment"))
        val vm = createViewModel()

        // Must be null, not emptyList(): the sheet relies on this to avoid the empty-state blink.
        assertNull(vm.comments.value)

        vm.openComments(postId)
        assertTrue(vm.showCommentSheet.value)
        assertEquals(postId, vm.selectedPostId.value)

        val comments = withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertEquals(listOf("first comment"), comments.map { it.content })
    }

    @Test
    fun openingEmptyPostResolvesToRealEmptyList() = runBlocking {
        val postId = repo.insertPost(PostEntity(identityId = null, content = "no comments"))
        val vm = createViewModel()

        vm.openComments(postId)
        val comments = withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertTrue(comments.isEmpty())
    }

    @Test
    fun switchingPostClearsStaleCommentsBeforeNewPostEmits() = runBlocking {
        val postA = repo.insertPost(PostEntity(identityId = null, content = "post A"))
        repo.insertComment(CommentEntity(postId = postA, identityId = null, content = "old comment"))
        val postB = repo.insertPost(PostEntity(identityId = null, content = "post B"))
        repo.insertComment(CommentEntity(postId = postB, identityId = null, content = "new comment"))
        val vm = createViewModel()

        vm.openComments(postA)
        val first = withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertEquals(listOf("old comment"), first.map { it.content })

        vm.openComments(postB)
        // On an unconfined test dispatcher Room may already have delivered post B's rows before
        // this line; pending (null) or post B's real rows are fine, post A's rows are not.
        val during = vm.comments.value
        assertTrue(during == null || during.map { it.content } == listOf("new comment"))

        val second = withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertEquals(listOf("new comment"), second.map { it.content })
    }

    @Test
    fun hiddenCommentsNeverAppearInHomeSheet() = runBlocking {
        val postId = repo.insertPost(PostEntity(identityId = null, content = "hello"))
        repo.insertComment(CommentEntity(postId = postId, identityId = null, content = "visible"))
        val hiddenId = repo.insertComment(
            CommentEntity(postId = postId, identityId = null, content = "hidden")
        )
        repo.setCommentHidden(hiddenId, true)
        val vm = createViewModel()

        vm.openComments(postId)
        val comments = withTimeout(5_000) { vm.comments.filterNotNull().first() }
        assertEquals(listOf("visible"), comments.map { it.content })
        assertTrue(comments.none { it.hiddenAt != 0L })

        // Restoring in detail must make the comment visible in an already-open home sheet too.
        repo.setCommentHidden(hiddenId, false)
        val restored = withTimeout(5_000) {
            vm.comments.filterNotNull().first { list -> list.any { it.id == hiddenId } }
        }
        assertEquals(setOf("visible", "hidden"), restored.map { it.content }.toSet())
    }

    @Test
    fun closeCommentsResetsToUnloaded() = runBlocking {
        val postId = repo.insertPost(PostEntity(identityId = null, content = "hello"))
        repo.insertComment(CommentEntity(postId = postId, identityId = null, content = "kept"))
        val vm = createViewModel()

        vm.openComments(postId)
        withTimeout(5_000) { vm.comments.filterNotNull().first() }
        vm.closeComments()

        assertNull(vm.comments.value)
        assertNull(vm.selectedPostId.value)
    }
}
