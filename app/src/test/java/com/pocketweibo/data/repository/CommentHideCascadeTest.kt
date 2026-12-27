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
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Hiding a comment must hide its replies and sub-replies; restoring it brings the subtree back. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class CommentHideCascadeTest {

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
    fun hidingCommentAlsoHidesRepliesAndSubReplies() = runBlocking {
        val alice = db.identityDao().insert(IdentityEntity(name = "Alice", isActive = true))
        val postId = db.postDao().insert(PostEntity(identityId = alice, content = "post"))
        val root = repo.insertCommentWithOptionalVoice(postId, alice, "root", null)
        val sibling = repo.insertCommentWithOptionalVoice(postId, alice, "sibling", null)
        val reply = repo.insertCommentWithOptionalVoice(postId, alice, "reply", null, root)
        val subReply = repo.insertCommentWithOptionalVoice(postId, alice, "sub-reply", null, reply)

        repo.setCommentHidden(root, true)

        val byId = db.commentDao().getCommentsByPost(postId, alice).first().associateBy { it.id }
        assertNotEquals(0L, byId.getValue(root).hiddenAt)
        assertNotEquals(0L, byId.getValue(reply).hiddenAt)
        assertNotEquals(0L, byId.getValue(subReply).hiddenAt)
        assertEquals(0L, byId.getValue(sibling).hiddenAt)
    }

    @Test
    fun restoringCommentAlsoRestoresRepliesAndSubReplies() = runBlocking {
        val alice = db.identityDao().insert(IdentityEntity(name = "Alice", isActive = true))
        val postId = db.postDao().insert(PostEntity(identityId = alice, content = "post"))
        val root = repo.insertCommentWithOptionalVoice(postId, alice, "root", null)
        val reply = repo.insertCommentWithOptionalVoice(postId, alice, "reply", null, root)
        val subReply = repo.insertCommentWithOptionalVoice(postId, alice, "sub-reply", null, reply)

        repo.setCommentHidden(root, true)
        repo.setCommentHidden(root, false)

        val rows = db.commentDao().getCommentsByPost(postId, alice).first()
        assertEquals(setOf(root, reply, subReply), rows.map { it.id }.toSet())
        assertEquals(emptyList<Long>(), rows.filter { it.hiddenAt != 0L }.map { it.id })
    }

    @Test
    fun hidingSubReplyLeavesParentAndOtherRepliesVisible() = runBlocking {
        val alice = db.identityDao().insert(IdentityEntity(name = "Alice", isActive = true))
        val postId = db.postDao().insert(PostEntity(identityId = alice, content = "post"))
        val root = repo.insertCommentWithOptionalVoice(postId, alice, "root", null)
        val reply = repo.insertCommentWithOptionalVoice(postId, alice, "reply", null, root)
        val otherReply = repo.insertCommentWithOptionalVoice(postId, alice, "other", null, root)
        val subReply = repo.insertCommentWithOptionalVoice(postId, alice, "sub-reply", null, reply)

        repo.setCommentHidden(subReply, true)

        val byId = db.commentDao().getCommentsByPost(postId, alice).first().associateBy { it.id }
        assertEquals(0L, byId.getValue(root).hiddenAt)
        assertEquals(0L, byId.getValue(reply).hiddenAt)
        assertEquals(0L, byId.getValue(otherReply).hiddenAt)
        assertNotEquals(0L, byId.getValue(subReply).hiddenAt)
    }
}
