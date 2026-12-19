package com.pocketweibo.ui.screens.detail

import com.pocketweibo.ui.theme.ThemeSpecs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PostDetailSurfaceTest {

    @Test
    fun detailCardGradientStartsFromFeedCardColorAndStaysSubtle() {
        ThemeSpecs.BuiltInThemes.forEach { spec ->
            listOf(spec.light, spec.dark).forEach { colors ->
                val (top, bottom) = detailCardGradient(colors)
                assertEquals(colors.card, top)
                // Subtle tonal shift for depth, but not a flat uniform block or a separate palette.
                assertNotEquals(colors.card, bottom)
                assertNotEquals(colors.background, bottom)
            }
        }
    }
}
