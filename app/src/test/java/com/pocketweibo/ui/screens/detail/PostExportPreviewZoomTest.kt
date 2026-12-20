package com.pocketweibo.ui.screens.detail

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Test

class PostExportPreviewZoomTest {

    @Test
    fun clampPreviewPan_isZeroAtFitAndClampsToScaledEdges() {
        assertEquals(Offset.Zero, clampPreviewPan(Offset(120f, -80f), 1f, 1000f, 2000f))
        assertEquals(Offset.Zero, clampPreviewPan(Offset(120f, -80f), 2f, 0f, 2000f))

        val bounds = clampPreviewPan(Offset(900f, -2000f), 2f, 1000f, 2000f)
        assertEquals(Offset(500f, -1000f), bounds)

        val inside = clampPreviewPan(Offset(-120f, 300f), 2f, 1000f, 2000f)
        assertEquals(Offset(-120f, 300f), inside)
    }

    @Test
    fun pinchZoom_keepsFocalPointUnderFingersAndAppliesPan() {
        val width = 1000f
        val height = 2000f
        val center = Offset(width / 2f, height / 2f)
        val startScale = 2f
        val startOffset = Offset(-100f, 200f)
        val centroid = Offset(600f, 1200f)
        val centroidRel = centroid - center
        val focalPoint = (centroidRel - startOffset) / startScale

        val next = applyPreviewZoomGesture(
            scale = startScale,
            offset = startOffset,
            zoom = 1.25f,
            pan = Offset(18f, -24f),
            centroid = centroid,
            widthPx = width,
            heightPx = height,
        )

        assertEquals(2.5f, next.scale, 0.0001f)
        // Focal content point stays under the fingers, shifted slightly by the pan.
        val screenAfter = focalPoint * next.scale + next.offset
        assertEquals(centroidRel.x + 18f, screenAfter.x, 0.01f)
        assertEquals(centroidRel.y - 24f, screenAfter.y, 0.01f)

        val again = applyPreviewZoomGesture(
            scale = startScale,
            offset = startOffset,
            zoom = 1.25f,
            pan = Offset(18f, -24f),
            centroid = centroid,
            widthPx = width,
            heightPx = height,
        )
        assertEquals(next, again)
    }

    @Test
    fun zoomingOutToFitOrBeyond_resetsScaleAndOffset() {
        val reset = applyPreviewZoomGesture(
            scale = 1.5f,
            offset = Offset(120f, -90f),
            zoom = 0.5f,
            pan = Offset(40f, 40f),
            centroid = Offset(300f, 600f),
            widthPx = 1000f,
            heightPx = 2000f,
        )
        assertEquals(1f, reset.scale, 0.0001f)
        assertEquals(Offset.Zero, reset.offset)

        val floored = applyPreviewZoomGesture(
            scale = 1f,
            offset = Offset.Zero,
            zoom = 1f,
            pan = Offset(35f, 0f),
            centroid = Offset(500f, 1000f),
            widthPx = 1000f,
            heightPx = 2000f,
        )
        assertEquals(PreviewZoomTransform(1f, Offset.Zero), floored)
    }

    @Test
    fun pinchZoom_clampsToMaxScaleAndViewportEdges() {
        val next = applyPreviewZoomGesture(
            scale = 2.5f,
            offset = Offset.Zero,
            zoom = 4f,
            pan = Offset(6000f, -7000f),
            centroid = Offset(500f, 1000f),
            widthPx = 1000f,
            heightPx = 2000f,
        )
        assertEquals(PreviewZoomMaxScale, next.scale, 0.0001f)
        val maxX = 1000f * (PreviewZoomMaxScale - 1f) / 2f
        val maxY = 2000f * (PreviewZoomMaxScale - 1f) / 2f
        assertEquals(Offset(maxX, -maxY), next.offset)
    }

    @Test
    fun singleFingerDragPansWhenZoomed() {
        val next = applyPreviewZoomGesture(
            scale = 2f,
            offset = Offset.Zero,
            zoom = 1f,
            pan = Offset(30f, 40f),
            centroid = Offset(500f, 1000f),
            widthPx = 1000f,
            heightPx = 2000f,
        )
        assertEquals(2f, next.scale, 0.0001f)
        assertEquals(Offset(30f, 40f), next.offset)
    }

    @Test
    fun doubleTapZoomsAroundTapAndResetsWhenZoomed() {
        val width = 1000f
        val height = 2000f
        val tap = Offset(750f, 500f)
        val tapRel = tap - Offset(width / 2f, height / 2f)

        val zoomed = previewDoubleTapTransform(
            currentScale = 1f,
            tap = tap,
            widthPx = width,
            heightPx = height,
        )
        assertEquals(PreviewDoubleTapZoomScale, zoomed.scale, 0.0001f)
        // The tapped content point stays under the tap after zooming.
        val screenAfter = tapRel * zoomed.scale + zoomed.offset
        assertEquals(tapRel.x, screenAfter.x, 0.01f)
        assertEquals(tapRel.y, screenAfter.y, 0.01f)

        val reset = previewDoubleTapTransform(
            currentScale = zoomed.scale,
            tap = Offset(100f, 100f),
            widthPx = width,
            heightPx = height,
        )
        assertEquals(PreviewZoomTransform(1f, Offset.Zero), reset)
    }

    @Test
    fun doubleTapClampsRequestedScaleAndHandlesZeroViewport() {
        val capped = previewDoubleTapTransform(
            currentScale = 1f,
            tap = Offset(0f, 0f),
            widthPx = 1000f,
            heightPx = 1000f,
            zoomScale = 99f,
        )
        assertEquals(PreviewZoomMaxScale, capped.scale, 0.0001f)

        val empty = previewDoubleTapTransform(
            currentScale = 1f,
            tap = Offset(0f, 0f),
            widthPx = 0f,
            heightPx = 0f,
        )
        assertEquals(PreviewDoubleTapZoomScale, empty.scale, 0.0001f)
        assertEquals(Offset.Zero, empty.offset)
    }
}
