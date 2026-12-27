package com.pocketweibo.ui.screens.detail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentHeaderCountsTest {

    @Test
    fun visibleOnlyCountUsesVisibleTotal() {
        val counts = commentHeaderCounts(visibleCount = 3, hiddenCount = 0)
        assertEquals(3, counts.total)
        assertTrue(counts.hasComments)
        assertFalse(counts.hasHidden)
    }

    @Test
    fun hiddenCommentsAreSeparatedFromVisibleCount() {
        val counts = commentHeaderCounts(visibleCount = 2, hiddenCount = 1)
        assertEquals(2, counts.visible)
        assertEquals(1, counts.hidden)
        assertEquals(3, counts.total)
        assertTrue(counts.hasComments)
        assertTrue(counts.hasHidden)
    }

    @Test
    fun allHiddenCommentsStillReportTotalAndVisibleZero() {
        val counts = commentHeaderCounts(visibleCount = 0, hiddenCount = 2)
        assertEquals(0, counts.visible)
        assertEquals(2, counts.hidden)
        assertEquals(2, counts.total)
        assertTrue(counts.hasComments)
        assertTrue(counts.hasHidden)
    }

    @Test
    fun negativeInputsAreClampedToZero() {
        val counts = commentHeaderCounts(visibleCount = -1, hiddenCount = -2)
        assertEquals(0, counts.total)
        assertFalse(counts.hasComments)
        assertFalse(counts.hasHidden)
    }
}
