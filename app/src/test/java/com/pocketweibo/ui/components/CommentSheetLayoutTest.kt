package com.pocketweibo.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** F-067: the home comment sheet stays half-screen until the keyboard needs room. */
class CommentSheetLayoutTest {

    @Test
    fun sheetKeepsHalfScreenWithoutKeyboardAndExpandsForIme() {
        assertEquals(0.5f, commentSheetHeightFraction(imeVisible = false), 0.0001f)
        assertEquals(0.92f, commentSheetHeightFraction(imeVisible = true), 0.0001f)
    }

    @Test
    fun jumpToPostIsHiddenWhileImeIsVisible() {
        val noop: () -> Unit = {}
        assertFalse(commentSheetJumpToPostAction(imeVisible = true, onJumpToPost = noop) != null)
        assertFalse(commentSheetJumpToPostAction(imeVisible = true, onJumpToPost = null) != null)
        assertEquals(noop, commentSheetJumpToPostAction(imeVisible = false, onJumpToPost = noop))
        assertEquals(null, commentSheetJumpToPostAction(imeVisible = false, onJumpToPost = null))
    }

    @Test
    fun deleteWindowAllowsRecentCommentsAndRejectsOlderOnes() {
        val now = System.currentTimeMillis()
        val fortyEightHoursMs = 48L * 60L * 60L * 1000L

        assertTrue(isCommentWithinDeleteWindow(now))
        assertTrue(isCommentWithinDeleteWindow(now - fortyEightHoursMs + 5_000L))
        assertFalse(isCommentWithinDeleteWindow(now - fortyEightHoursMs - 5_000L))
    }
}
