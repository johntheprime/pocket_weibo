package com.pocketweibo.ui.components

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class PocketDropdownMenuTest {
    private val window = IntSize(1080, 1920)

    @Test
    fun ltrMenuAlignsToAnchorTrailingEdgeBelow() {
        val offset = computePocketMenuOffset(
            anchorBounds = IntRect(900, 40, 1020, 140),
            windowSize = window,
            popupSize = IntSize(600, 300),
            layoutDirection = LayoutDirection.Ltr,
            margin = 16
        )
        assertEquals(IntOffset(420, 156), offset)
    }

    @Test
    fun rtlMenuAlignsToAnchorLeadingEdge() {
        val offset = computePocketMenuOffset(
            anchorBounds = IntRect(60, 40, 180, 140),
            windowSize = window,
            popupSize = IntSize(600, 300),
            layoutDirection = LayoutDirection.Rtl,
            margin = 16
        )
        assertEquals(IntOffset(60, 156), offset)
    }

    @Test
    fun menuFlipsAboveWhenNoRoomBelow() {
        val offset = computePocketMenuOffset(
            anchorBounds = IntRect(700, 1700, 820, 1800),
            windowSize = window,
            popupSize = IntSize(600, 400),
            layoutDirection = LayoutDirection.Ltr,
            margin = 16
        )
        assertEquals(IntOffset(220, 1284), offset)
    }

    @Test
    fun menuClampsHorizontallyAndVerticallyOnNarrowScreens() {
        val offset = computePocketMenuOffset(
            anchorBounds = IntRect(20, 100, 100, 180),
            windowSize = IntSize(400, 500),
            popupSize = IntSize(600, 700),
            layoutDirection = LayoutDirection.Ltr,
            margin = 16
        )
        assertEquals(IntOffset(16, 16), offset)
    }

    @Test
    fun ltrMenuKeepsSafeEdgeInsetAndSeparateAnchorGap() {
        val offset = computePocketMenuOffset(
            anchorBounds = IntRect(1020, 40, 1080, 140),
            windowSize = window,
            popupSize = IntSize(700, 400),
            layoutDirection = LayoutDirection.Ltr,
            margin = 16,
            anchorGap = 8
        )
        // Right edge stays 16px from the window edge; top opens 8px below the anchor.
        assertEquals(IntOffset(1080 - 700 - 16, 148), offset)
    }
}
