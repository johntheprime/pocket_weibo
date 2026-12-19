package com.pocketweibo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.ThemeIds

/** F-102: built-in theme catalog. Add a new theme here; pickers and lookups pick it up. */
object ThemeSpecs {
    private fun c(hex: Long): Color = Color(hex)

    private fun palette(
        isDark: Boolean,
        background: Long,
        surface: Long,
        card: Long,
        surfaceMuted: Long,
        textPrimary: Long,
        textSecondary: Long,
        textTertiary: Long,
        accent: Long,
        onAccent: Long,
        accentPressed: Long,
        accentSoft: Long,
        secondary: Long,
        divider: Long,
        outline: Long,
        danger: Long,
        success: Long,
        warning: Long,
        likeActive: Long,
        pressedOverlay: Long,
        avatarDefault: Long,
    ) = PocketColors(
        isDark = isDark,
        background = c(background),
        surface = c(surface),
        card = c(card),
        surfaceMuted = c(surfaceMuted),
        textPrimary = c(textPrimary),
        textSecondary = c(textSecondary),
        textTertiary = c(textTertiary),
        accent = c(accent),
        onAccent = c(onAccent),
        accentPressed = c(accentPressed),
        accentSoft = c(accentSoft),
        secondary = c(secondary),
        divider = c(divider),
        outline = c(outline),
        danger = c(danger),
        success = c(success),
        warning = c(warning),
        likeActive = c(likeActive),
        pressedOverlay = c(pressedOverlay),
        avatarDefault = c(avatarDefault),
    )

    private val PaperLight = palette(
        isDark = false,
        background = 0xFFF5F5F3, surface = 0xFFFFFFFF, card = 0xFFFFFFFF, surfaceMuted = 0xFFF0F0EE,
        textPrimary = 0xFF242424, textSecondary = 0xFF6E6E6E, textTertiary = 0xFFA3A3A3,
        accent = 0xFFFD8225, onAccent = 0xFFFFFFFF, accentPressed = 0xFFE56F15, accentSoft = 0xFFFFF1E6,
        secondary = 0xFF4054B2, divider = 0xFFE5E5E2, outline = 0xFFC9C9C4,
        danger = 0xFFD9483B, success = 0xFF5E8A68, warning = 0xFFB48233, likeActive = 0xFFFF5136,
        pressedOverlay = 0x14000000, avatarDefault = 0xFF4A90D9,
    )
    private val PaperDark = palette(
        isDark = true,
        background = 0xFF121212, surface = 0xFF1B1B1D, card = 0xFF1F1F22, surfaceMuted = 0xFF27272B,
        textPrimary = 0xFFF2F2F2, textSecondary = 0xFFB3B3B8, textTertiary = 0xFF7E7E85,
        accent = 0xFFFF9A45, onAccent = 0xFF1C1206, accentPressed = 0xFFE88532, accentSoft = 0xFF3A2515,
        secondary = 0xFF9FB0FF, divider = 0xFF303034, outline = 0xFF45454B,
        danger = 0xFFFF6B5E, success = 0xFF8FB393, warning = 0xFFD6A055, likeActive = 0xFFFF6B57,
        pressedOverlay = 0x1FFFFFFF, avatarDefault = 0xFF5AA2E8,
    )

    private val InkLight = palette(
        isDark = false,
        background = 0xFFF6F6F4, surface = 0xFFFFFFFF, card = 0xFFFFFFFF, surfaceMuted = 0xFFECECE9,
        textPrimary = 0xFF111111, textSecondary = 0xFF5C5C5C, textTertiary = 0xFF9A9A9A,
        accent = 0xFF1E1E1E, onAccent = 0xFFFFFFFF, accentPressed = 0xFF000000, accentSoft = 0xFFE8E8E5,
        secondary = 0xFF4A4A4A, divider = 0xFFE2E2DF, outline = 0xFFC8C8C4,
        danger = 0xFFC0392B, success = 0xFF4E7256, warning = 0xFF9A7630, likeActive = 0xFFC0392B,
        pressedOverlay = 0x14000000, avatarDefault = 0xFF6B7280,
    )
    private val InkDark = palette(
        isDark = true,
        background = 0xFF0F0F10, surface = 0xFF18181A, card = 0xFF1C1C1F, surfaceMuted = 0xFF242428,
        textPrimary = 0xFFF5F5F2, textSecondary = 0xFFB4B4B0, textTertiary = 0xFF80807C,
        accent = 0xFFF5F5F0, onAccent = 0xFF111111, accentPressed = 0xFFDEDED8, accentSoft = 0xFF2A2A2E,
        secondary = 0xFFA8A8A8, divider = 0xFF2E2E33, outline = 0xFF46464C,
        danger = 0xFFFF7A6E, success = 0xFF86B08F, warning = 0xFFD1AA64, likeActive = 0xFFFF7A6E,
        pressedOverlay = 0x1FFFFFFF, avatarDefault = 0xFF9CA3AF,
    )

    private val PineLight = palette(
        isDark = false,
        background = 0xFFF3F6F2, surface = 0xFFFFFFFF, card = 0xFFFFFFFF, surfaceMuted = 0xFFE8EFE7,
        textPrimary = 0xFF1B2A20, textSecondary = 0xFF5A6B5D, textTertiary = 0xFF94A396,
        accent = 0xFF2F7D58, onAccent = 0xFFFFFFFF, accentPressed = 0xFF246347, accentSoft = 0xFFE1F0E7,
        secondary = 0xFF4A6B8A, divider = 0xFFDFE8DF, outline = 0xFFC4D2C6,
        danger = 0xFFC7473A, success = 0xFF3F8A5B, warning = 0xFFA8782E, likeActive = 0xFFC7473A,
        pressedOverlay = 0x17000000, avatarDefault = 0xFF4E9A78,
    )
    private val PineDark = palette(
        isDark = true,
        background = 0xFF0F1512, surface = 0xFF17201B, card = 0xFF1B2620, surfaceMuted = 0xFF223029,
        textPrimary = 0xFFEEF5EF, textSecondary = 0xFFAEBCB1, textTertiary = 0xFF7D8E81,
        accent = 0xFF6FCB9F, onAccent = 0xFF0B1F15, accentPressed = 0xFF58B386, accentSoft = 0xFF1E3A2C,
        secondary = 0xFF9AB6CF, divider = 0xFF2B3A31, outline = 0xFF405447,
        danger = 0xFFFF7B6D, success = 0xFF8DD3A7, warning = 0xFFD7B06C, likeActive = 0xFFFF7B6D,
        pressedOverlay = 0x1FFFFFFF, avatarDefault = 0xFF5BAF8A,
    )

    private val OceanLight = palette(
        isDark = false,
        background = 0xFFF2F5F9, surface = 0xFFFFFFFF, card = 0xFFFFFFFF, surfaceMuted = 0xFFE7EDF5,
        textPrimary = 0xFF16202E, textSecondary = 0xFF566274, textTertiary = 0xFF93A0B0,
        accent = 0xFF2F6FB5, onAccent = 0xFFFFFFFF, accentPressed = 0xFF255C99, accentSoft = 0xFFE2EDF9,
        secondary = 0xFF3D7A8C, divider = 0xFFDEE6EF, outline = 0xFFC3CFDD,
        danger = 0xFFCC4A3F, success = 0xFF4B8765, warning = 0xFFA6792F, likeActive = 0xFFD9534F,
        pressedOverlay = 0x14000000, avatarDefault = 0xFF4E86C6,
    )
    private val OceanDark = palette(
        isDark = true,
        background = 0xFF0F141B, surface = 0xFF161E28, card = 0xFF1A2430, surfaceMuted = 0xFF212D3B,
        textPrimary = 0xFFEDF3FA, textSecondary = 0xFFADBACB, textTertiary = 0xFF7B8A9C,
        accent = 0xFF7DB5F2, onAccent = 0xFF0B1A2B, accentPressed = 0xFF66A0E0, accentSoft = 0xFF1D3148,
        secondary = 0xFF86C3D6, divider = 0xFF293646, outline = 0xFF3F5065,
        danger = 0xFFFF7F72, success = 0xFF8BC3A4, warning = 0xFFD9B06B, likeActive = 0xFFFF7F72,
        pressedOverlay = 0x1FFFFFFF, avatarDefault = 0xFF6DA1DD,
    )

    val PaperTheme = ThemeSpec(
        id = ThemeIds.PAPER,
        nameRes = R.string.theme_name_paper,
        summaryRes = R.string.theme_summary_paper,
        light = PaperLight,
        dark = PaperDark,
        shapes = PocketShapes(cardCorner = 12.dp, groupCorner = 16.dp, controlCorner = 10.dp, chipCorner = 10.dp),
    )
    val InkTheme = ThemeSpec(
        id = ThemeIds.INK,
        nameRes = R.string.theme_name_ink,
        summaryRes = R.string.theme_summary_ink,
        light = InkLight,
        dark = InkDark,
        shapes = PocketShapes(cardCorner = 8.dp, groupCorner = 12.dp, controlCorner = 8.dp, chipCorner = 8.dp),
    )
    val PineTheme = ThemeSpec(
        id = ThemeIds.PINE,
        nameRes = R.string.theme_name_pine,
        summaryRes = R.string.theme_summary_pine,
        light = PineLight,
        dark = PineDark,
        shapes = PocketShapes(cardCorner = 14.dp, groupCorner = 18.dp, controlCorner = 12.dp, chipCorner = 12.dp),
    )
    val OceanTheme = ThemeSpec(
        id = ThemeIds.OCEAN,
        nameRes = R.string.theme_name_ocean,
        summaryRes = R.string.theme_summary_ocean,
        light = OceanLight,
        dark = OceanDark,
        shapes = PocketShapes(cardCorner = 12.dp, groupCorner = 16.dp, controlCorner = 10.dp, chipCorner = 10.dp),
    )

    val BuiltInThemes: List<ThemeSpec> = listOf(PaperTheme, InkTheme, PineTheme, OceanTheme)

    /** Resolves a stored ID to a built-in theme; falls back to [PaperTheme]. */
    fun byId(id: String?): ThemeSpec {
        val normalized = ThemeIds.normalize(id)
        return BuiltInThemes.firstOrNull { it.id == normalized } ?: PaperTheme
    }
}
