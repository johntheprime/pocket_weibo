package com.pocketweibo.ui.util

import com.pocketweibo.data.local.dao.CommentWithIdentity
import org.junit.Assert.assertEquals
import org.junit.Test

/** Replies must appear below the comment they answered, with root comments newest first. */
class CommentThreadOrderTest {

    private fun row(id: Long, createdAt: Long, replyTo: Long? = null) = CommentWithIdentity(
        id = id,
        postId = 1,
        identityId = null,
        identityName = "Author$id",
        identityAvatarResName = null,
        identityCustomAvatarUri = null,
        content = "comment $id",
        audioPath = "",
        createdAt = createdAt,
        replyingToCommentId = replyTo,
        replyingToIdentityName = null,
        likeCount = 0,
        likedBy = "",
        isLikedByMe = false
    )

    @Test
    fun repliesAppearBelowTheirOriginalCommentInCreationOrder() {
        // Room emits newest first (createdAt DESC): reply3, reply1, rootNew, rootOld, reply2, reply0.
        val rows = listOf(
            row(5, 60, replyTo = 3),   // reply to a reply of rootOld
            row(4, 50, replyTo = 1),   // second reply of rootNew
            row(1, 40),                // rootNew
            row(3, 30, replyTo = 1),   // first reply of rootNew
            row(2, 20),                // rootOld
            row(6, 10, replyTo = 2),   // reply of rootOld
        )
        // Newest root first, each root immediately followed by its reply chain in creation order.
        assertEquals(listOf(1L, 3L, 4L, 5L, 2L, 6L), orderCommentsAsThread(rows).map { it.id })
    }

    @Test
    fun deletedOrHiddenParentMakesChildrenRoots() {
        val rows = listOf(row(3, 30, replyTo = 99), row(2, 20), row(4, 10, replyTo = 99))
        assertEquals(listOf(3L, 2L, 4L), orderCommentsAsThread(rows).map { it.id })
    }

    @Test
    fun cyclicReplyIdsDoNotHang() {
        val rows = listOf(row(1, 10, replyTo = 2), row(2, 20, replyTo = 1))
        assertEquals(emptyList<Long>(), orderCommentsAsThread(rows).map { it.id })
    }

    @Test
    fun emptyInputStaysEmpty() {
        assertEquals(emptyList<Long>(), orderCommentsAsThread(emptyList()).map { it.id })
    }
}
