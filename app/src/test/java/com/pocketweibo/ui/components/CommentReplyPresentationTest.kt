package com.pocketweibo.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.local.dao.CommentWithIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** F-147: single-level reply indent and inline `@<name>` mention only for replies to replies. */
class CommentReplyPresentationTest {

    private fun row(id: Long, replyTo: Long? = null, parentName: String? = null) = CommentWithIdentity(
        id = id,
        postId = 1,
        identityId = null,
        identityName = "Alice",
        identityAvatarResName = null,
        identityCustomAvatarUri = null,
        content = "body",
        audioPath = "",
        createdAt = id,
        replyingToCommentId = replyTo,
        replyingToIdentityName = parentName,
        likeCount = 0,
        likedBy = "",
        isLikedByMe = false
    )

    @Test
    fun onlyRepliesToRepliesGetInlineMention() {
        val root = row(1)
        val directReply = row(2, replyTo = 1, parentName = "RootAuthor")
        val nestedReply = row(3, replyTo = 2, parentName = "DirectAuthor")
        val deepReply = row(4, replyTo = 3, parentName = "NestedAuthor")
        val replyIds = commentReplyIds(listOf(root, directReply, nestedReply, deepReply))
        assertEquals(setOf(2L, 3L, 4L), replyIds)

        assertNull(inlineReplyMention(root, replyIds, "@deleted", "Anonymous"))
        assertNull(inlineReplyMention(directReply, replyIds, "@deleted", "Anonymous"))
        assertEquals("@DirectAuthor", inlineReplyMention(nestedReply, replyIds, "@deleted", "Anonymous"))
        assertEquals("@NestedAuthor", inlineReplyMention(deepReply, replyIds, "@deleted", "Anonymous"))
    }

    @Test
    fun deletedOrAnonymousParentUsesLocalizedLabel() {
        val replyIds = setOf(10L)
        // A deleted parent is no longer present in the list, so its id is not in replyIds.
        val deletedParent = row(2, replyTo = 10, parentName = null)
        val anonParent = row(3, replyTo = 10, parentName = AnonymousIdentity.NAME_KEY)
        assertEquals("@deleted", inlineReplyMention(deletedParent, emptySet(), "deleted", "Anonymous"))
        assertEquals("@Anonymous", inlineReplyMention(anonParent, replyIds, "deleted", "Anonymous"))
    }

    @Test
    fun mentionIsInlineWithSingleSpaceAndAccentColor() {
        val accent = Color(0xFFFF8200)
        val withMention = commentBodyWithInlineMention("hello", "@Bob", accent)
        assertEquals("@Bob hello", withMention.text)
        assertEquals(1, withMention.spanStyles.size)
        assertEquals(0, withMention.spanStyles[0].start)
        assertEquals(4, withMention.spanStyles[0].end)
        assertEquals(accent, withMention.spanStyles[0].item.color)

        val withoutMention = commentBodyWithInlineMention("hello", null, accent)
        assertEquals("hello", withoutMention.text)
        assertTrue(withoutMention.spanStyles.isEmpty())
    }

    @Test
    fun everyReplyUsesTheSameSingleIndentLevel() {
        val base = 12.dp
        assertEquals(base, commentCardStartPadding(base, null))
        val indent = commentCardStartPadding(base, 42L)
        assertEquals(base + COMMENT_REPLY_INDENT, indent)
        // A reply of a reply gets the exact same indent, never a second step.
        assertEquals(indent, commentCardStartPadding(base, 99L))
    }
}
