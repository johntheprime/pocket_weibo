package com.pocketweibo.ui.screens.detail

import com.pocketweibo.data.prefs.SurfaceTone
import com.pocketweibo.ui.theme.SurfaceRole
import com.pocketweibo.ui.theme.ThemeSpecs
import com.pocketweibo.ui.theme.resolveSurfaceColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PostDetailSurfaceTest {

    @Test
    fun autoSurfacesDistinguishListDetailAndCommentsPerTheme() {
        ThemeSpecs.BuiltInThemes.forEach { spec ->
            listOf(spec.light, spec.dark).forEach { colors ->
                val list = resolveSurfaceColor(colors, SurfaceTone.AUTO, SurfaceRole.POST_LIST)
                val detail = resolveSurfaceColor(colors, SurfaceTone.AUTO, SurfaceRole.POST_DETAIL)
                val comment = resolveSurfaceColor(colors, SurfaceTone.AUTO, SurfaceRole.COMMENT)
                assertEquals(colors.card, list)
                assertNotEquals(list, detail)
                assertNotEquals(list, comment)
                assertNotEquals(detail, comment)
            }
        }
    }

    @Test
    fun detailCardGradientStartsFromTintedDetailSurfaceAndStaysSubtle() {
        ThemeSpecs.BuiltInThemes.forEach { spec ->
            listOf(spec.light, spec.dark).forEach { colors ->
                val (top, bottom) = detailCardGradient(colors)
                assertEquals(
                    resolveSurfaceColor(colors, SurfaceTone.AUTO, SurfaceRole.POST_DETAIL),
                    top
                )
                assertNotEquals(colors.card, top)
                assertNotEquals(top, bottom)
                assertNotEquals(colors.background, bottom)
            }
        }
    }

    @Test
    fun explicitToneOverridesRoleAutoAndAdaptsToDarkMode() {
        val paper = ThemeSpecs.PaperTheme
        val lightWarm = resolveSurfaceColor(paper.light, SurfaceTone.WARM, SurfaceRole.COMMENT)
        val darkWarm = resolveSurfaceColor(paper.dark, SurfaceTone.WARM, SurfaceRole.COMMENT)
        assertNotEquals(lightWarm, darkWarm)
        assertEquals(
            resolveSurfaceColor(paper.light, SurfaceTone.WARM, SurfaceRole.POST_LIST),
            lightWarm
        )
    }
}
