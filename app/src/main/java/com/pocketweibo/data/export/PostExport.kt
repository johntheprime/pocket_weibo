package com.pocketweibo.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.pocketweibo.R
import com.pocketweibo.data.media.ShareCache
import com.pocketweibo.ui.util.findActivity
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min

/**
 * Renders one post as a warm-paper, editorial-style PDF or tall PNG, or sends it to the system
 * print service. All formats share the same measured ops so print preview matches the PDF.
 */
object PostExport {
    const val PDF_MIME = "application/pdf"
    const val PNG_MIME = "image/png"

    private const val EXPORT_FILE_PREFIX = "pocket_weibo_post"
    private const val PREVIEW_DIR = "export_preview"


    fun labels(context: Context, options: PostExportOptions): PostExportLabels {
        val appName = context.getString(R.string.app_name)
        return PostExportLabels(
            headerAppName = if (options.headerAppName) appName.uppercase(Locale.getDefault()) else null,
            footerAppName = if (options.footerAppName) {
                context.getString(R.string.post_export_footer_app_name, appName)
            } else {
                null
            },
            commentsTitle = context.getString(R.string.post_export_comments_title),
            pageFormat = context.getString(R.string.post_export_page_fmt),
            truncated = context.getString(R.string.post_export_truncated),
            printJob = context.getString(R.string.post_export_print_job),
        )
    }

    fun renderPdf(labels: PostExportLabels, data: PostExportData): RenderedPdf {
        // Decode attached photos at ~3x page points (~216 dpi) so printed PDFs stay sharp.
        val ops = PostExportRenderer.buildOps(labels, data, maxContentHeight = null, pixelScale = 3f)
        val pages = PostExportRenderer.paginate(ops)
        val document = PdfDocument()
        val pagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PostExportRenderer.PAPER
            style = Paint.Style.FILL
        }
        val rulePaint = PostExportRenderer.rulePaint(0.5f)
        val footerPaint = PostExportRenderer.textPaint(8f, PostExportRenderer.SECONDARY, bold = false)

        pages.forEachIndexed { index, range ->
            val page = document.startPage(
                PdfDocument.PageInfo.Builder(PostExportRenderer.PAGE_WIDTH, PostExportRenderer.PAGE_HEIGHT, index + 1).create(),
            )
            val canvas = page.canvas
            canvas.drawRect(0f, 0f, PostExportRenderer.PAGE_WIDTH.toFloat(), PostExportRenderer.PAGE_HEIGHT.toFloat(), pagePaint)
            var y = PostExportRenderer.TOP
            for (i in range) {
                ops[i].draw(canvas, PostExportRenderer.LEFT, y)
                y += ops[i].height
            }
            canvas.drawLine(PostExportRenderer.LEFT, PostExportRenderer.FOOTER_RULE_Y, PostExportRenderer.RIGHT, PostExportRenderer.FOOTER_RULE_Y, rulePaint)
            labels.footerAppName?.let { canvas.drawText(it, PostExportRenderer.LEFT, PostExportRenderer.FOOTER_BASELINE, footerPaint) }
            val pageNumber = String.format(labels.pageFormat, index + 1, pages.size)
            canvas.drawText(
                pageNumber,
                PostExportRenderer.RIGHT - footerPaint.measureText(pageNumber),
                PostExportRenderer.FOOTER_BASELINE,
                footerPaint,
            )
            document.finishPage(page)
        }

        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return RenderedPdf(out.toByteArray(), pages.size)
    }

    fun renderPng(
        labels: PostExportLabels,
        data: PostExportData,
        resolution: PngResolution = PngResolution.DEFAULT,
    ): ByteArray {
        val scale = resolution.widthPx / PostExportRenderer.PAGE_WIDTH.toFloat()
        val maxHeightPx = min(PostExportRenderer.PNG_MAX_HEIGHT, (PostExportRenderer.PNG_MAX_PIXELS / resolution.widthPx).toInt())
        val maxLogicalHeight = maxHeightPx / scale
        val reserve = if (labels.footerAppName == null) 22f else 34f
        val ops = PostExportRenderer.buildOps(
            labels,
            data,
            maxContentHeight = maxLogicalHeight - PostExportRenderer.TOP - reserve - 26f,
            pixelScale = scale,
        )
        val contentHeight = ops.sumOf { it.height.toDouble() }.toFloat()
        val logicalHeight = min(maxLogicalHeight, PostExportRenderer.TOP + contentHeight + reserve)
        val bitmapHeight = ceil(logicalHeight * scale).toInt().coerceIn(1, maxHeightPx)
        val bitmap = Bitmap.createBitmap(resolution.widthPx, bitmapHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(PostExportRenderer.PAPER)
        canvas.save()
        canvas.scale(scale, scale)
        var y = PostExportRenderer.TOP
        ops.forEach { op ->
            op.draw(canvas, PostExportRenderer.LEFT, y)
            y += op.height
        }
        labels.footerAppName?.let {
            canvas.drawText(
                it,
                PostExportRenderer.LEFT,
                bitmapHeight / scale - 12f,
                PostExportRenderer.textPaint(8f, PostExportRenderer.SECONDARY, bold = false),
            )
        }
        canvas.restore()

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    /** Starts the system print flow using the same PDF layout as [renderPdf]. */
    fun print(
        context: Context,
        labels: PostExportLabels,
        rendered: RenderedPdf,
    ): Boolean {
        val activity = context.findActivity() ?: return false
        val manager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val bytes = rendered.bytes
        val pageCount = rendered.pageCount
        val documentName = exportFileName("pdf")
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(documentName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pageCount)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                if (destination == null) {
                    callback.onWriteFailed("No destination")
                    return
                }
                try {
                    ParcelFileDescriptor.AutoCloseOutputStream(destination).use { it.write(bytes) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }

            override fun onFinish() = Unit
        }
        manager.print(labels.printJob, adapter, null)
        return true
    }

    /** Timestamped export name so successive exports never overwrite each other. */
    fun exportFileName(extension: String, now: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(now))
        return "${EXPORT_FILE_PREFIX}_$stamp.$extension"
    }

    /** Picks a cache/shared file with the timestamped name, adding a suffix on collision. */
    fun uniqueExportFile(
        context: Context,
        extension: String,
        now: Long = System.currentTimeMillis(),
    ): File {
        val base = exportFileName(extension, now).removeSuffix(".$extension")
        var file = ShareCache.file(context, "$base.$extension")
        var suffix = 2
        while (file.exists()) {
            file = ShareCache.file(context, "${base}_$suffix.$extension")
            suffix++
        }
        return file
    }

    fun writeExportFile(
        context: Context,
        extension: String,
        bytes: ByteArray,
        now: Long = System.currentTimeMillis(),
    ): File {
        val file = uniqueExportFile(context, extension, now)
        writeFile(file, bytes)
        return file
    }

    /** Writes a PDF copy to app-private cache purely for in-app preview (not shared). */
    fun writePreviewPdf(context: Context, bytes: ByteArray): File {
        val dir = File(context.cacheDir, PREVIEW_DIR).apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - 60 * 60 * 1000L
        dir.listFiles()?.forEach { stale -> if (stale.lastModified() < cutoff) stale.delete() }
        val file = File(dir, "preview_${System.currentTimeMillis()}.pdf")
        file.writeBytes(bytes)
        return file
    }

    fun writeFile(file: File, bytes: ByteArray) {
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    fun shareFile(context: Context, file: File, mime: String, chooserTitle: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }


}
