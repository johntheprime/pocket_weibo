package com.pocketweibo.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.pocketweibo.data.prefs.SurfaceStyle
import com.pocketweibo.data.prefs.SurfaceTone

/** F-111: which surface is being tinted. AUTO maps each role to its own subtle theme wash. */
enum class SurfaceRole { POST_LIST, POST_DETAIL, COMMENT }

fun SurfaceStyle.toneFor(role: SurfaceRole): SurfaceTone = when (role) {
    SurfaceRole.POST_LIST -> postList
    SurfaceRole.POST_DETAIL -> postDetail
    SurfaceRole.COMMENT -> comment
}

/**
 * Pure palette resolution so surface tints stay theme-aware in light and dark mode and can be
 * unit-tested without Compose. AUTO keeps the post list on the plain card color, gives the detail
 * card a soft accent wash, and gives comments a soft secondary wash — visibly distinct by default.
 */
fun resolveSurfaceColor(colors: PocketColors, tone: SurfaceTone, role: SurfaceRole): Color {
    if (tone != SurfaceTone.AUTO) {
        return when (tone) {
            SurfaceTone.PLAIN -> colors.card
            SurfaceTone.WARM -> if (colors.isDark) Color(0xFF29221A) else Color(0xFFFBF4E9)
            SurfaceTone.SAGE -> if (colors.isDark) Color(0xFF1A241D) else Color(0xFFEEF4EE)
            SurfaceTone.SKY -> if (colors.isDark) Color(0xFF18222D) else Color(0xFFECF3FA)
            SurfaceTone.ROSE -> if (colors.isDark) Color(0xFF261C20) else Color(0xFFFBF0F2)
            SurfaceTone.LAVENDER -> if (colors.isDark) Color(0xFF201C2B) else Color(0xFFF3F0FB)
            SurfaceTone.AUTO -> colors.card
        }
    }
    return when (role) {
        SurfaceRole.POST_LIST -> colors.card
        SurfaceRole.POST_DETAIL -> lerp(colors.card, colors.accentSoft, if (colors.isDark) 0.50f else 0.55f)
        SurfaceRole.COMMENT -> lerp(colors.card, colors.secondary, if (colors.isDark) 0.10f else 0.07f)
    }
}

@Composable
fun surfaceColorFor(role: SurfaceRole): Color {
    val colors = PocketTheme.colors
    return resolveSurfaceColor(colors, PocketTheme.style.surface.toneFor(role), role)
}
