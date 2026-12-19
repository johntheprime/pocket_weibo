package com.pocketweibo.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketweibo.data.prefs.UiStyle
import com.pocketweibo.ui.theme.ThemeSpecs.BuiltInThemes

/**
 * F-102: every semantic color a theme owns. Screens should reference these (or the legacy
 * aliases in Color.kt) instead of literal colors so switching a theme restyles the whole app.
 */
data class PocketColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val card: Color,
    val surfaceMuted: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentPressed: Color,
    val accentSoft: Color,
    val secondary: Color,
    val divider: Color,
    val outline: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val likeActive: Color,
    val pressedOverlay: Color,
    val avatarDefault: Color,
)

/** Shape tokens a theme can vary (corner radii + gutters). */
data class PocketShapes(
    val cardCorner: Dp = 12.dp,
    val groupCorner: Dp = 16.dp,
    val controlCorner: Dp = 10.dp,
    val chipCorner: Dp = 10.dp,
    val cardPadding: Dp = 12.dp,
    val screenPadding: Dp = 16.dp,
)

/** A complete built-in theme: identity, localized name/summary and light/dark palettes. */
data class ThemeSpec(
    val id: String,
    val nameRes: Int,
    val summaryRes: Int,
    val light: PocketColors,
    val dark: PocketColors,
    val shapes: PocketShapes,
) {
    fun colors(useDark: Boolean): PocketColors = if (useDark) dark else light
}

val LocalPocketColors = staticCompositionLocalOf { BuiltInThemes.first().light }
val LocalPocketShapes = staticCompositionLocalOf { PocketShapes() }
val LocalUiStyle = staticCompositionLocalOf { UiStyle.Default }
