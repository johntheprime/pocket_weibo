package com.pocketweibo.data.repository

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.data.local.AppDatabase
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.local.entity.PostEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Flat, infinitely deep comment replies: stored as a chain via replyingToCommentId. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class CommentReplyChainTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: WeiboRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = WeiboRepository(
            db,
            db.identityDao(),
            db.identityScheduleDao(),
            db.postDao(),
            db.commentDao(),
            db.postReminderDao(),
            db.postReminderFiringDao(),
            db.topicDao(),
            ctx
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun repliesOfAnyDepthStayFlatWithImmediateParentHint() = runBlocking {
        val alice = db.identityDao().insert(IdentityEntity(name = "Alice", isActive = true))
        val bob = db.identityDao().insert(IdentityEntity(name = "Bob"))
        val postId = db.postDao().insert(PostEntity(identityId = alice, content = "post"))

        var parentId: Long? = null
        val ids = mutableListOf<Long>()
        val authors = listOf(alice, bob, alice, bob, alice, bob)
        authors.forEachIndexed { index, authorId ->
            val id = repo.insertCommentWithOptionalVoice(
                postId = postId,
                identityId = authorId,
                text = "comment $index",
                preparedVoice = null,
                replyingToCommentId = parentId,
            )
            assertTrue(id > 0L)
            ids.add(id)
            parentId = id
        }

        val rows = db.commentDao().getCommentsByPost(postId, alice).first()
        // One flat list, no nesting levels; every reply points to the immediately previous row.
        assertEquals(authors.size, rows.size)
        assertTrue(rows.all { it.postId == postId })
        val byId = rows.associateBy { it.id }
        assertNull(byId[ids[0]]!!.replyingToCommentId)
        for (i in 1 until ids.size) {
            assertEquals(ids[i - 1], byId[ids[i]]!!.replyingToCommentId)
            val expectedParentName = if ((i - 1) % 2 == 0) "Alice" else "Bob"
            assertEquals(expectedParentName, byId[ids[i]]!!.replyingToIdentityName)
        }
    }

    @Test
    fun deletedParentLeavesGenericReplyHint() = runBlocking {
        val alice = db.identityDao().insert(IdentityEntity(name = "Alice", isActive = true))
        val postId = db.postDao().insert(PostEntity(identityId = alice, content = "post"))
        val parent = repo.insertCommentWithOptionalVoice(postId, alice, "parent", null)
        val child = repo.insertCommentWithOptionalVoice(postId, alice, "child", null, parent)

        db.commentDao().delete(db.commentDao().getEntityById(parent)!!)

        val rows = db.commentDao().getCommentsByPost(postId, alice).first()
        assertEquals(1, rows.size)
        assertEquals(child, rows[0].id)
        assertEquals(parent, rows[0].replyingToCommentId)
        assertNull(rows[0].replyingToIdentityName)
    }

    @Test
    fun backupRoundTripKeepsReplyChain() = runBlocking {
        val alice = db.identityDao().insert(IdentityEntity(name = "Alice", isActive = true))
        val postId = db.postDao().insert(PostEntity(identityId = alice, content = "post"))
        val first = repo.insertCommentWithOptionalVoice(postId, alice, "first", null)
        val second = repo.insertCommentWithOptionalVoice(postId, alice, "second", null, first)
        repo.insertCommentWithOptionalVoice(postId, alice, "third", null, second)

        val json = repo.exportAllData()
        assertTrue(repo.importData(json, override = true))

        val rows = db.commentDao().getCommentsByPost(postId, alice).first()
        assertEquals(3, rows.size)
        val byId = rows.associateBy { it.id }
        assertNull(byId.values.single { it.content == "first" }.replyingToCommentId)
        val secondRow = byId.values.single { it.content == "second" }
        val thirdRow = byId.values.single { it.content == "third" }
        assertEquals(byId.values.single { it.content == "first" }.id, secondRow.replyingToCommentId)
        assertEquals("Alice", secondRow.replyingToIdentityName)
        assertEquals(secondRow.id, thirdRow.replyingToCommentId)
        assertEquals("Alice", thirdRow.replyingToIdentityName)
    }
}
