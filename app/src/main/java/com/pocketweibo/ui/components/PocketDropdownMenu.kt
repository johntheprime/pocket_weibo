package com.pocketweibo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
    minWidth: Dp = 220.dp,
    maxWidth: Dp = 300.dp,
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
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            ),
            shadowElevation = 14.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                if (header != null) {
                    Text(
                        text = header,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                    )
                }
                content()
            }
        }
    }
}

/**
 * Icon-led menu row: a soft tinted icon tile, title with optional supporting line, optional
 * trailing count badge, and a highlighted state for the current choice. `destructive` switches
 * the row to the error color for irreversible actions.
 */
@Composable
fun PocketMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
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
    val iconTileColor = when {
        destructive -> colors.error.copy(alpha = 0.10f)
        selected -> WeiboOrange.copy(alpha = 0.14f)
        else -> colors.onSurfaceVariant.copy(alpha = 0.09f)
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 1.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) WeiboOrange.copy(alpha = 0.10f) else Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(iconTileColor, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = text,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (destructive) colors.error else colors.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .background(
                            colors.onSurfaceVariant.copy(alpha = 0.09f),
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = WeiboOrange,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(18.dp)
                )
            }
        }
    }
}

@Composable
fun PocketMenuDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Divider(
            modifier = Modifier.padding(horizontal = 12.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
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
