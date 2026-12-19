package com.pocketweibo.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import com.pocketweibo.data.prefs.ThemeIds
import com.pocketweibo.data.prefs.UiStyle

/** Legacy flag kept for components that branch on dark mode. */
val LocalDarkTheme = compositionLocalOf { false }

/** UI text scale (1f = system default) applied through [LocalDensity] to every `sp` value. */
val LocalUiFontScale = compositionLocalOf { 1f }

/** Post-body/comment text scale (1f = system default), independent of [LocalUiFontScale]. */
val LocalPostFontScale = compositionLocalOf { 1f }

/** F-102: active theme tokens and user style overrides. */
object PocketTheme {
    val colors: PocketColors
        @Composable get() = LocalPocketColors.current
    val shapes: PocketShapes
        @Composable get() = LocalPocketShapes.current
    val style: UiStyle
        @Composable get() = LocalUiStyle.current
}

/**
 * Post-body size relative to the UI scale: the post setting is absolute, so divide out the
 * UI multiplier that [LocalDensity] already applies to every `sp` value.
 */
@Composable
private fun postFontFactor(): Float = LocalPostFontScale.current / LocalUiFontScale.current

/** Scales an explicit post-body/comment `sp` size by the post font-size setting. */
@Composable
fun postTextSize(size: TextUnit): TextUnit {
    val factor = postFontFactor()
    return if (factor == 1f || size == TextUnit.Unspecified) size else size * factor
}

/** Scales a post-body [TextStyle] (including its line height) by the post font-size setting. */
@Composable
fun postTextStyle(style: TextStyle): TextStyle {
    val factor = postFontFactor()
    if (factor == 1f) return style
    return style.copy(
        fontSize = postTextSize(style.fontSize),
        lineHeight = postTextSize(style.lineHeight)
    )
}

private fun PocketColors.toColorScheme(): ColorScheme {
    val onSecondary = if (isDark) Color(0xFF141414) else Color.White
    return if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentSoft,
            onPrimaryContainer = accent,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = accentSoft,
            onSecondaryContainer = accent,
            tertiary = success,
            onTertiary = Color(0xFF102016),
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceMuted,
            onSurfaceVariant = textSecondary,
            outline = outline,
            outlineVariant = divider,
            error = danger,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentSoft,
            onPrimaryContainer = accent,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = accentSoft,
            onSecondaryContainer = accent,
            tertiary = success,
            onTertiary = Color.White,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceMuted,
            onSurfaceVariant = textSecondary,
            outline = outline,
            outlineVariant = divider,
            error = danger,
            onError = Color.White,
        )
    }
}

/** Maps a Material You dynamic scheme into the theme token set (Android 12+). */
fun dynamicPocketColors(scheme: ColorScheme, dark: Boolean): PocketColors {
    val base = ThemeSpecs.PaperTheme.colors(dark)
    return base.copy(
        isDark = dark,
        background = scheme.background,
        surface = scheme.surface,
        card = scheme.surface,
        surfaceMuted = scheme.surfaceVariant,
        textPrimary = scheme.onSurface,
        textSecondary = scheme.onSurfaceVariant,
        textTertiary = scheme.onSurfaceVariant.copy(alpha = 0.66f),
        accent = scheme.primary,
        onAccent = scheme.onPrimary,
        accentPressed = scheme.primary.copy(alpha = 0.85f),
        accentSoft = scheme.primaryContainer,
        secondary = scheme.secondary,
        divider = scheme.outlineVariant,
        outline = scheme.outline,
        danger = scheme.error,
        likeActive = scheme.error,
        pressedOverlay = scheme.onSurface.copy(alpha = 0.08f),
        avatarDefault = scheme.primary,
    )
}

@Composable
fun PocketWeiboTheme(
    /** F-102: selected built-in theme ID; unknown IDs fall back to the paper theme. */
    themeId: String = ThemeIds.PAPER,
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** FP-P3: wallpaper-based colors (Android 12+); overrides the theme palette when enabled. */
    dynamicColor: Boolean = false,
    uiFontScale: Float = 1f,
    postFontScale: Float = 1f,
    uiStyle: UiStyle = UiStyle.Default,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val spec = remember(themeId) { ThemeSpecs.byId(themeId) }
    val dynamicAvailable = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colors = if (dynamicAvailable) {
        val scheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        remember(scheme, darkTheme) { dynamicPocketColors(scheme, darkTheme) }
    } else {
        remember(spec, darkTheme) { spec.colors(darkTheme) }
    }
    val materialScheme = remember(colors) { colors.toColorScheme() }
    val density = LocalDensity.current
    val scaledDensity = Density(density.density, density.fontScale * uiFontScale)

    CompositionLocalProvider(
        LocalPocketColors provides colors,
        LocalPocketShapes provides spec.shapes,
        LocalUiStyle provides uiStyle,
        LocalDarkTheme provides darkTheme,
        LocalUiFontScale provides uiFontScale,
        LocalPostFontScale provides postFontScale,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}
