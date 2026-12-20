package com.pocketweibo.ui.screens.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.theme.PocketTheme
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val PreviewZoomMaxScale = 3f
internal const val PreviewDoubleTapZoomScale = 2f
internal const val PreviewZoomedThreshold = 1.02f

internal data class PreviewZoomTransform(
    val scale: Float,
    val offset: Offset,
)

/** Keeps the scaled preview covering the viewport so no empty gaps appear while panning. */
internal fun clampPreviewPan(
    offset: Offset,
    scale: Float,
    widthPx: Float,
    heightPx: Float,
): Offset {
    if (scale <= 1f || widthPx <= 0f || heightPx <= 0f) return Offset.Zero
    val maxX = widthPx * (scale - 1f) / 2f
    val maxY = heightPx * (scale - 1f) / 2f
    return Offset(
        offset.x.coerceIn(-maxX, maxX),
        offset.y.coerceIn(-maxY, maxY),
    )
}

/**
 * Applies one pinch/pan step around [centroid] (keep the preview point under the fingers fixed),
 * then pans by [pan] and clamps to the viewport. Dropping to 1× clears any pan offset.
 */
internal fun applyPreviewZoomGesture(
    scale: Float,
    offset: Offset,
    zoom: Float,
    pan: Offset,
    centroid: Offset,
    widthPx: Float,
    heightPx: Float,
    maxScale: Float = PreviewZoomMaxScale,
): PreviewZoomTransform {
    val newScale = (scale * zoom).coerceIn(1f, maxScale)
    if (newScale <= 1.001f) return PreviewZoomTransform(1f, Offset.Zero)
    val center = Offset(widthPx * 0.5f, heightPx * 0.5f)
    val centroidRel = centroid - center
    val ratio = newScale / scale
    val zoomedOffset = (offset - centroidRel) * ratio + centroidRel
    return PreviewZoomTransform(
        scale = newScale,
        offset = clampPreviewPan(zoomedOffset + pan, newScale, widthPx, heightPx),
    )
}

/**
 * Double tap toggles between fit (1×) and [zoomScale]× around the tapped point. When already
 * zoomed, any double tap resets to fit.
 */
internal fun previewDoubleTapTransform(
    currentScale: Float,
    tap: Offset,
    widthPx: Float,
    heightPx: Float,
    zoomScale: Float = PreviewDoubleTapZoomScale,
): PreviewZoomTransform {
    if (currentScale > PreviewZoomedThreshold) {
        return PreviewZoomTransform(1f, Offset.Zero)
    }
    val target = zoomScale.coerceIn(1f, PreviewZoomMaxScale)
    if (widthPx <= 0f || heightPx <= 0f) return PreviewZoomTransform(target, Offset.Zero)
    val center = Offset(widthPx * 0.5f, heightPx * 0.5f)
    val tapRel = tap - center
    return PreviewZoomTransform(
        scale = target,
        offset = clampPreviewPan(tapRel * (1f - target), target, widthPx, heightPx),
    )
}

/**
 * F-130: post export preview zoom surface. Pinch to zoom, double-tap to toggle zoom around the
 * tap, drag to pan while zoomed; at 1× single-finger drags pass through to the underlying preview
 * scroll (long PNG / PDF pages). The zoom pill stays fixed over the preview and also lets people
 * zoom/reset with one tap.
 */
@Composable
internal fun ZoomablePreview(
    resetKey: Any?,
    modifier: Modifier = Modifier,
    content: @Composable (zoomed: Boolean) -> Unit,
) {
    var scale by remember(resetKey) { mutableFloatStateOf(1f) }
    var offset by remember(resetKey) { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val zoomed = scale > PreviewZoomedThreshold

    Box(modifier = modifier.clipToBounds()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { newSize ->
                    if (newSize != viewportSize) {
                        viewportSize = newSize
                        if (scale > 1f && newSize.width > 0 && newSize.height > 0) {
                            offset = clampPreviewPan(
                                offset,
                                scale,
                                newSize.width.toFloat(),
                                newSize.height.toFloat(),
                            )
                        }
                    }
                }
                // Initial pass so zoom/pan wins over the preview's own vertical scroll once active.
                .pointerInput(resetKey) {
                    detectPreviewTransformGestures(
                        allowSingleFingerPan = { scale > PreviewZoomedThreshold },
                    ) { centroid, pan, zoom ->
                        val width = viewportSize.width.toFloat()
                        val height = viewportSize.height.toFloat()
                        if (width > 0f && height > 0f) {
                            val next = applyPreviewZoomGesture(
                                scale = scale,
                                offset = offset,
                                zoom = zoom,
                                pan = pan,
                                centroid = centroid,
                                widthPx = width,
                                heightPx = height,
                            )
                            scale = next.scale
                            offset = next.offset
                        }
                    }
                }
                .pointerInput(resetKey) {
                    detectTapGestures(
                        onDoubleTap = { tap ->
                            val width = viewportSize.width.toFloat()
                            val height = viewportSize.height.toFloat()
                            if (width > 0f && height > 0f) {
                                val next = previewDoubleTapTransform(
                                    currentScale = scale,
                                    tap = tap,
                                    widthPx = width,
                                    heightPx = height,
                                )
                                scale = next.scale
                                offset = next.offset
                            }
                        },
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin.Center
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            ) {
                content(zoomed)
            }
        }

        PreviewZoomPill(
            zoomed = zoomed,
            percent = (scale * 100).roundToInt().coerceAtLeast(100),
            onToggle = {
                when {
                    zoomed -> {
                        scale = 1f
                        offset = Offset.Zero
                    }
                    viewportSize.width > 0 && viewportSize.height > 0 -> {
                        scale = PreviewDoubleTapZoomScale.coerceIn(1f, PreviewZoomMaxScale)
                        offset = Offset.Zero
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
        )
    }
}

@Composable
private fun PreviewZoomPill(
    zoomed: Boolean,
    percent: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    val shape = RoundedCornerShape(50)
    val description = stringResource(
        if (zoomed) R.string.post_export_preview_zoom_reset_cd
        else R.string.post_export_preview_zoom_in_cd,
        percent,
    )
    Surface(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { contentDescription = description },
        shape = shape,
        color = colors.surface,
        contentColor = colors.accent,
        border = BorderStroke(1.dp, colors.divider),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (zoomed) Icons.Default.Restore else Icons.Default.ZoomIn,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(R.string.post_export_preview_zoom_value, percent),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Like detectTransformGestures but reads on the Initial pass (before inner scrollables) and only
 * consumes once the gesture is a pinch or an allowed pan, so single-finger scrolling still works
 * at 1× while zoomed panning/pinching cannot scroll the preview underneath.
 */
private suspend fun PointerInputScope.detectPreviewTransformGestures(
    allowSingleFingerPan: () -> Boolean,
    onGesture: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var pastTouchSlop = false
        var zoomAccum = 1f
        var panAccum = Offset.Zero
        val touchSlop = viewConfiguration.touchSlop
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val zoomChange = event.calculateZoom()
            val panChange = event.calculatePan()
            if (!pastTouchSlop) {
                zoomAccum *= zoomChange
                panAccum += panChange
                val centroidSize = event.calculateCentroidSize(useCurrent = false)
                val zoomMotion = abs(1f - zoomAccum) * centroidSize
                val panMotion = panAccum.getDistance()
                val touchCount = event.changes.count { it.pressed }
                val allowPan = allowSingleFingerPan()
                val crossSlop = when {
                    zoomMotion > touchSlop -> true
                    allowPan -> panMotion > touchSlop
                    else -> touchCount >= 2 && panMotion > touchSlop
                }
                if (crossSlop) pastTouchSlop = true
            }
            if (pastTouchSlop) {
                if (zoomChange != 1f || panChange != Offset.Zero) {
                    onGesture(
                        event.calculateCentroid(useCurrent = false),
                        panChange,
                        zoomChange,
                    )
                }
                for (change in event.changes) {
                    if (change.positionChanged()) change.consume()
                }
            }
        } while (event.changes.any { it.pressed })
    }
}
