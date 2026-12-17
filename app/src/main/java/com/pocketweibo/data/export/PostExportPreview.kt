package com.pocketweibo.data.export

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File

/** Previewable result of rendering a post export before it is shared. */
sealed interface PostExportPreview {
    val format: PostExportFormat
    val bytes: ByteArray

    class Png(override val bytes: ByteArray) : PostExportPreview {
        override val format: PostExportFormat = PostExportFormat.PNG
    }

    class Pdf(
        override val bytes: ByteArray,
        val previewFile: File,
        val pageCount: Int,
    ) : PostExportPreview {
        override val format: PostExportFormat = PostExportFormat.PDF

        fun cleanup() {
            previewFile.delete()
        }
    }
}

/** UI state while the export is being rendered and then previewed. */
sealed interface PostExportPreviewState {
    val format: PostExportFormat

    data class Loading(override val format: PostExportFormat) : PostExportPreviewState
    data class Ready(
        override val format: PostExportFormat,
        val preview: PostExportPreview,
    ) : PostExportPreviewState
}

private const val PREVIEW_MAX_WIDTH = 900
private const val PREVIEW_MAX_HEIGHT = 8_000

/** Decodes a downsampled bitmap of the tall PNG for an in-app preview. */
fun decodePngPreview(bytes: ByteArray, targetWidthPx: Int = PREVIEW_MAX_WIDTH): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    while (
        sampleSize < 16 &&
        (bounds.outWidth / sampleSize > targetWidthPx * 2 ||
            bounds.outHeight / sampleSize > PREVIEW_MAX_HEIGHT)
    ) {
        sampleSize *= 2
    }
    return BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sampleSize },
    )
}

/** Renders one PDF page to a bitmap for preview; opens the renderer per page to stay memory-light. */
fun renderPdfPreviewPage(
    file: File,
    pageIndex: Int,
    targetWidthPx: Int = PREVIEW_MAX_WIDTH,
): Bitmap? {
    var descriptor: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null
    var page: PdfRenderer.Page? = null
    return try {
        val localDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        descriptor = localDescriptor
        val localRenderer = PdfRenderer(localDescriptor)
        renderer = localRenderer
        if (pageIndex !in 0 until localRenderer.pageCount) {
            null
        } else {
            val localPage = localRenderer.openPage(pageIndex)
            page = localPage
            val scale = targetWidthPx / localPage.width.toFloat()
            val height = (targetWidthPx * localPage.height / localPage.width.toFloat())
                .toInt()
                .coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(targetWidthPx, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            val matrix = Matrix().apply { postScale(scale, scale) }
            localPage.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        }
    } catch (e: Exception) {
        null
    } finally {
        runCatching { page?.close() }
        runCatching { renderer?.close() }
        runCatching { descriptor?.close() }
    }
}
