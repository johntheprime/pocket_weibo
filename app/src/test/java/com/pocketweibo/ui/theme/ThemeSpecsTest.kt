package com.pocketweibo.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pocketweibo.data.prefs.AppearanceMode
import com.pocketweibo.data.prefs.ThemeIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSpecsTest {

    @Test
    fun builtInThemesCoverEveryThemeId() {
        assertEquals(ThemeIds.all.toSet(), ThemeSpecs.BuiltInThemes.map { it.id }.toSet())
        assertEquals(
            ThemeSpecs.BuiltInThemes.size,
            ThemeSpecs.BuiltInThemes.map { it.id }.distinct().size
        )
    }

    @Test
    fun unknownThemeIdFallsBackToPaper() {
        assertEquals(ThemeIds.PAPER, ThemeIds.normalize(null))
        assertEquals(ThemeIds.PAPER, ThemeIds.normalize("does-not-exist"))
        assertEquals(ThemeIds.INK, ThemeIds.normalize(ThemeIds.INK))
        assertEquals(ThemeIds.PAPER, ThemeSpecs.byId("does-not-exist").id)
        assertEquals(ThemeIds.PINE, ThemeSpecs.byId(ThemeIds.PINE).id)
    }

    @Test
    fun everyThemeDefinesReadableLightAndDarkPalettes() {
        ThemeSpecs.BuiltInThemes.forEach { theme ->
            assertNotEquals(0, theme.nameRes)
            assertNotEquals(0, theme.summaryRes)
            assertTrue("${theme.id} light flag", !theme.light.isDark)
            assertTrue("${theme.id} dark flag", theme.dark.isDark)
            listOf(theme.light, theme.dark).forEach { palette ->
                assertNotEquals(theme.id + " text/background", palette.background, palette.textPrimary)
                assertNotEquals(theme.id + " accent/background", palette.background, palette.accent)
                assertNotEquals(theme.id + " surface/background", palette.background, palette.surface)
                assertNotEquals(theme.id + " accent/onAccent", palette.accent, palette.onAccent)
            }
            assertEquals(theme.light, theme.colors(false))
            assertEquals(theme.dark, theme.colors(true))
            assertTrue(theme.shapes.cardCorner > 0.dp)
            assertTrue(theme.shapes.groupCorner > 0.dp)
            assertTrue(theme.shapes.screenPadding > 0.dp)
        }
    }

    @Test
    fun paperThemeKeepsDefaultLightLook() {
        val base = ThemeSpecs.PaperTheme.light
        assertEquals(Color(0xFFF5F5F3), base.background)
        assertEquals(Color(0xFFFD8225), base.accent)
        assertEquals(Color(0xFFFFFFFF), base.surface)
    }

    @Test
    fun appearanceModeNormalizesAndResolvesDark() {
        assertEquals(AppearanceMode.SYSTEM, AppearanceMode.normalize(null))
        assertEquals(AppearanceMode.SYSTEM, AppearanceMode.normalize("sepia"))
        assertEquals(AppearanceMode.DARK, AppearanceMode.normalize(AppearanceMode.DARK))
        assertTrue(AppearanceMode.resolveDark(AppearanceMode.SYSTEM, systemDark = true))
        assertFalse(AppearanceMode.resolveDark(AppearanceMode.SYSTEM, systemDark = false))
        assertFalse(AppearanceMode.resolveDark(AppearanceMode.LIGHT, systemDark = true))
        assertTrue(AppearanceMode.resolveDark(AppearanceMode.DARK, systemDark = false))
    }

    @Test
    fun dynamicPaletteMapsSchemeColorsIntoThemeTokens() {
        val scheme = lightColorScheme(
            primary = Color(0xFF112233),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFAABBCC),
            secondary = Color(0xFF334455),
            background = Color(0xFFF0F1F2),
            onBackground = Color(0xFF101010),
            surface = Color(0xFFFEFEFE),
            onSurface = Color(0xFF111111),
            surfaceVariant = Color(0xFFE5E6E7),
            onSurfaceVariant = Color(0xFF555555),
            outline = Color(0xFF888888),
            outlineVariant = Color(0xFFCCCCCC),
            error = Color(0xFFBB0000),
        )
        val mapped = dynamicPocketColors(scheme, dark = false)
        assertEquals(Color(0xFF112233), mapped.accent)
        assertEquals(Color(0xFFFFFFFF), mapped.onAccent)
        assertEquals(Color(0xFFAABBCC), mapped.accentSoft)
        assertEquals(Color(0xFFF0F1F2), mapped.background)
        assertEquals(Color(0xFFFEFEFE), mapped.surface)
        assertEquals(Color(0xFF111111), mapped.textPrimary)
        assertEquals(Color(0xFF555555), mapped.textSecondary)
        assertEquals(Color(0xFFBB0000), mapped.danger)
        assertFalse(mapped.isDark)
    }
}
