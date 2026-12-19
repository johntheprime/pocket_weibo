package com.pocketweibo.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketweibo.ui.theme.LocalDarkTheme

/**
 * Warm, low-glare canvas behind the post detail cards. Pure neutral gray plus pure
 * white cards looked like flat stickers on bright screens; a slightly warmer backdrop
 * lets the paper-toned cards sit naturally.
 */
@Composable
internal fun detailCanvasColor(): Color =
    if (LocalDarkTheme.current) Color(0xFF121212) else Color(0xFFF0EEEA)

/** Solid fill for non-card detail chrome (composer dock) matching the paper-tone cards. */
@Composable
internal fun detailChromeColor(): Color =
    if (LocalDarkTheme.current) Color(0xFF1E1E1D) else Color(0xFFF9F7F3)

/**
 * Soft paper-like card surface for the post detail screen: a subtle top-lit vertical
 * gradient instead of flat pure white, a warm low-contrast hairline, and a diffuse
 * ambient shadow for gentle depth.
 */
@Composable
internal fun Modifier.detailCard(
    shape: Shape,
    elevation: Dp = 2.dp,
    outline: Color? = null
): Modifier {
    val dark = LocalDarkTheme.current
    val brush = if (dark) {
        Brush.verticalGradient(listOf(Color(0xFF242423), Color(0xFF1D1D1C)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFAF8F4), Color(0xFFF4F1EC)))
    }
    val outlineColor = outline ?: if (dark) Color.White.copy(alpha = 0.07f) else Color(0xFFE6E1D8)
    val ambient = if (dark) Color.Black.copy(alpha = 0.32f) else Color(0xFF5A4A38).copy(alpha = 0.12f)
    val spot = if (dark) Color.Black.copy(alpha = 0.24f) else Color(0xFF5A4A38).copy(alpha = 0.08f)

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = ambient,
            spotColor = spot
        )
        .clip(shape)
        .background(brush, shape)
        .border(0.8.dp, outlineColor, shape)
}
