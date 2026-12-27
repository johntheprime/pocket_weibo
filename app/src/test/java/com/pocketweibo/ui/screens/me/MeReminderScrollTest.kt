package com.pocketweibo.ui.screens.me

import org.junit.Assert.assertEquals
import org.junit.Test

class MeReminderScrollTest {

    @Test
    fun targetRowIndexMatchesFlatOuterListLayout() {
        val ids = listOf(10L, 20L, 30L)
        // Without identity info: profile(0), stats(1), header(2), rows(3,4,5).
        assertEquals(2, pendingReminderRowScrollIndex(null, false, ids))
        assertEquals(3, pendingReminderRowScrollIndex(10L, false, ids))
        assertEquals(5, pendingReminderRowScrollIndex(30L, false, ids))
        // With identity info: profile(0), info(1), stats(2), header(3), rows(4,5,6).
        assertEquals(3, pendingReminderRowScrollIndex(null, true, ids))
        assertEquals(6, pendingReminderRowScrollIndex(30L, true, ids))
    }

    @Test
    fun missingTargetOrEmptyListFallsBackSafely() {
        assertEquals(2, pendingReminderRowScrollIndex(999L, false, listOf(10L, 20L, 30L)))
        assertEquals(1, pendingReminderRowScrollIndex(10L, false, emptyList()))
        assertEquals(2, pendingReminderRowScrollIndex(10L, true, emptyList()))
    }
}
