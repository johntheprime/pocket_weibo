package com.pocketweibo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.pocketweibo.data.prefs.IconTextMode
import com.pocketweibo.ui.theme.WeiboOrange

private val MenuEdgeMargin = 16.dp
private val MenuAnchorGap = 8.dp
private val MenuRowShape = RoundedCornerShape(12.dp)

/**
 * Anchored dropdown menu shared across the app (F-104 aesthetic pass): the popup aligns with the
 * trailing edge of its anchor, stays at least 16dp away from window edges, opens 8dp below the
 * anchor, flips above when there is not enough room below, and renders a comfortably sized rounded
 * surface with a subtle border and shadow. Place it in the same `Box` as the trigger composable.
 */
@Composable
fun PocketDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    header: String? = null,
    minWidth: Dp = 200.dp,
    maxWidth: Dp = 280.dp,
    /** F-111: symbol-only menus render as a horizontal strip of icon buttons. */
    horizontal: Boolean = false,
    content: @Composable () -> Unit
) {
    if (!expanded) return
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val edgeMarginPx = with(density) { MenuEdgeMargin.roundToPx() }
    val anchorGapPx = with(density) { MenuAnchorGap.roundToPx() }
    val positionProvider = remember(layoutDirection, edgeMarginPx, anchorGapPx) {
        PocketMenuPositionProvider(layoutDirection, edgeMarginPx, anchorGapPx)
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            modifier = modifier.widthIn(min = minWidth, max = maxWidth),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            ),
            shadowElevation = 10.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = if (horizontal) {
                    Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                } else {
                    Modifier
                        .width(IntrinsicSize.Max)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                }
            ) {
                if (horizontal) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        content()
                    }
                } else {
                    if (header != null) {
                        Text(
                            text = header,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                start = 10.dp,
                                end = 10.dp,
                                top = 6.dp,
                                bottom = 4.dp
                            )
                        )
                    }
                    content()
                }
            }
        }
    }
}

/**
 * F-104: comfortable menu row with a rounded selected/press background. Minimum height is 44dp
 * (still compact, but large enough to read and tap in real use), 14.5sp title, 20dp leading icon
 * and an optional trailing count badge / selected check.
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
    enabled: Boolean = true,
    /** F-109: show icon and text, icon only, or text only. */
    iconTextMode: IconTextMode = IconTextMode.ICON_AND_TEXT,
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
    val background = when {
        !enabled || !selected -> Color.Transparent
        else -> WeiboOrange.copy(alpha = 0.10f)
    }
    val compact = iconTextMode == IconTextMode.ICON_ONLY
    val showIcon = icon != null && iconTextMode != IconTextMode.TEXT_ONLY
    val showText = !compact
    val labelCd = if (trailingText != null) "$text $trailingText" else text
    Row(
        modifier = modifier
            .then(if (compact) Modifier.size(44.dp) else Modifier.fillMaxWidth())
            .clip(MenuRowShape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = labelCd }
            .then(if (compact) Modifier else Modifier.heightIn(min = 44.dp))
            .padding(horizontal = if (compact) 0.dp else 12.dp, vertical = if (compact) 0.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start
    ) {
        if (showIcon && icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            if (showText) Spacer(modifier = Modifier.width(10.dp))
        }
        if (showText) {
            Text(
                text = text,
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showText && trailingText != null) {
            Text(
                text = trailingText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (destructive) colors.error else colors.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .background(
                        colors.onSurfaceVariant.copy(alpha = 0.08f),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = WeiboOrange,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(16.dp)
            )
        }
    }
}

@Composable
fun PocketMenuDivider(
    modifier: Modifier = Modifier,
    /** F-111: vertical separator used inside a horizontal symbol-only menu. */
    vertical: Boolean = false,
) {
    val color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    if (vertical) {
        Box(
            modifier = modifier
                .padding(horizontal = 4.dp)
                .width(1.dp)
                .height(28.dp)
                .background(color, RoundedCornerShape(1.dp))
        )
        return
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp, horizontal = 6.dp)
    ) {
        Divider(thickness = 1.dp, color = color)
    }
}

/** Pure placement math for [PocketMenuPositionProvider]; exposed for unit tests. */
internal fun computePocketMenuOffset(
    anchorBounds: IntRect,
    windowSize: IntSize,
    popupSize: IntSize,
    layoutDirection: LayoutDirection,
    margin: Int,
    anchorGap: Int = margin
): IntOffset {
    val rawX = if (layoutDirection == LayoutDirection.Ltr) {
        anchorBounds.right - popupSize.width
    } else {
        anchorBounds.left
    }
    val maxX = (windowSize.width - popupSize.width - margin).coerceAtLeast(margin)
    val x = rawX.coerceIn(margin, maxX)

    val below = anchorBounds.bottom + anchorGap
    val above = anchorBounds.top - popupSize.height - anchorGap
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
    private val edgeMargin: Int,
    private val anchorGap: Int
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
        margin = edgeMargin,
        anchorGap = anchorGap
    )
}
