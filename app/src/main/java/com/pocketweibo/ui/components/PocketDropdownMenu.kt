package com.pocketweibo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.pocketweibo.ui.theme.WeiboOrange

/**
 * Anchored dropdown menu shared across the app: the popup aligns with the trailing edge of its
 * anchor, flips above when there is not enough room below, and renders a rounded surface with a
 * subtle border and shadow. Place it in the same `Box` as the trigger composable.
 */
@Composable
fun PocketDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    header: String? = null,
    minWidth: Dp = 168.dp,
    maxWidth: Dp = 248.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val marginPx = with(density) { 8.dp.roundToPx() }
    val positionProvider = remember(layoutDirection, marginPx) {
        PocketMenuPositionProvider(layoutDirection, marginPx)
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            modifier = modifier
                .widthIn(min = minWidth, max = maxWidth),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            ),
            shadowElevation = 6.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                if (header != null) {
                    Text(
                        text = header,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.3.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 3.dp, bottom = 2.dp)
                    )
                }
                content()
            }
        }
    }
}

/**
 * Compact menu row built without Material's minimum touch-target wrapper so the height stays at
 * ~34dp instead of being forced to 48dp. Plain leading icon, single-line title, optional trailing
 * count badge and a highlighted state for the current choice.
 */
@Composable
fun PocketMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailingText: String? = null,
    selected: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = when {
        !enabled -> colors.onSurfaceVariant.copy(alpha = 0.38f)
        destructive -> colors.error
        selected -> WeiboOrange
        else -> colors.onSurface
    }
    val iconTint = when {
        !enabled -> colors.onSurfaceVariant.copy(alpha = 0.38f)
        destructive -> colors.error
        selected -> WeiboOrange
        else -> colors.onSurfaceVariant
    }
    val shape = RoundedCornerShape(10.dp)
    val background = if (selected) WeiboOrange.copy(alpha = 0.08f) else Color.Transparent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp)
            .clip(shape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 34.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (destructive) colors.error else colors.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .background(
                        colors.onSurfaceVariant.copy(alpha = 0.07f),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = WeiboOrange,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(15.dp)
            )
        }
    }
}

@Composable
fun PocketMenuDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Divider(
            modifier = Modifier.padding(horizontal = 8.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    }
}

/** Pure placement math for [PocketMenuPositionProvider]; exposed for unit tests. */
internal fun computePocketMenuOffset(
    anchorBounds: IntRect,
    windowSize: IntSize,
    popupSize: IntSize,
    layoutDirection: LayoutDirection,
    margin: Int
): IntOffset {
    val rawX = if (layoutDirection == LayoutDirection.Ltr) {
        anchorBounds.right - popupSize.width
    } else {
        anchorBounds.left
    }
    val maxX = (windowSize.width - popupSize.width - margin).coerceAtLeast(margin)
    val x = rawX.coerceIn(margin, maxX)

    val below = anchorBounds.bottom + margin
    val above = anchorBounds.top - popupSize.height - margin
    val maxY = (windowSize.height - popupSize.height - margin).coerceAtLeast(margin)
    val y = when {
        below <= maxY -> below
        above >= margin -> above
        else -> below.coerceIn(margin, maxY)
    }
    return IntOffset(x, y)
}

private class PocketMenuPositionProvider(
    private val layoutDirection: LayoutDirection,
    private val margin: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset = computePocketMenuOffset(
        anchorBounds = anchorBounds,
        windowSize = windowSize,
        popupSize = popupContentSize,
        layoutDirection = this.layoutDirection,
        margin = margin
    )
}
