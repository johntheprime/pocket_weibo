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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketweibo.ui.theme.PocketColors
import com.pocketweibo.ui.theme.PocketTheme

/**
 * F-106: detail surfaces now follow the active theme and stay close to the cosy feed-list
 * palette instead of a separate warm-paper tint. The canvas equals the feed background; cards
 * start from the feed card color and only add a soft gradient/border/shadow for depth.
 */
@Composable
internal fun detailCanvasColor(): Color = PocketTheme.colors.background

/** Solid fill for non-card detail chrome (composer dock) matching the card surfaces. */
@Composable
internal fun detailChromeColor(): Color = PocketTheme.colors.surface

/** Pure gradient endpoints derived from palette tokens; exposed for unit tests. */
internal fun detailCardGradient(colors: PocketColors): Pair<Color, Color> =
    colors.card to lerp(colors.card, colors.background, 0.35f)

@Composable
internal fun Modifier.detailCard(
    shape: Shape,
    elevation: Dp = 2.dp,
    outline: Color? = null
): Modifier {
    val colors = PocketTheme.colors
    val (top, bottom) = detailCardGradient(colors)
    val brush = Brush.verticalGradient(listOf(top, bottom))
    val outlineColor = outline ?: colors.divider.copy(alpha = 0.75f)
    val ambient = if (colors.isDark) {
        Color.Black.copy(alpha = 0.32f)
    } else {
        colors.textPrimary.copy(alpha = 0.10f)
    }
    val spot = if (colors.isDark) {
        Color.Black.copy(alpha = 0.24f)
    } else {
        colors.textPrimary.copy(alpha = 0.06f)
    }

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
