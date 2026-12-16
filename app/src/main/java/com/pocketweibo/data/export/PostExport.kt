package com.pocketweibo.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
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
import com.pocketweibo.ui.util.findActivity
import java.io.ByteArrayOutputStream
import java.io.File

/** One visible comment, rendered below the post body in exported documents. */
data class PostExportComment(
    val author: String,
    val time: String,
    val body: String,
)

/** Snapshot of a single post (and its visible comments) for export/print. */
data class PostExportData(
    val author: String,
    val time: String,
    val body: String,
    val images: List<File>,
    val comments: List<PostExportComment>,
)

data class PostExportLabels(
    val title: String,
    val commentsTitle: String,
    val pageFormat: String,
    val truncated: String,
    val printJob: String,
)

data class RenderedPdf(val bytes: ByteArray, val pageCount: Int)

/**
 * Renders one post as a PDF or a tall PNG, or sends it to the system print service.
 * All formats share the same measured ops so the print preview matches the exported PDF.
 */
object PostExport {
    const val PDF_MIME = "application/pdf"
    const val PNG_MIME = "image/png"

    private const val PDF_PAGE_WIDTH = 595
    private const val PDF_PAGE_HEIGHT = 842
    private const val PDF_MARGIN = 36f
    private const val PNG_WIDTH = 1080
    private const val PNG_MARGIN = 56f
    private const val PNG_MAX_CONTENT_HEIGHT = 12_000f

    fun labels(context: Context): PostExportLabels = PostExportLabels(
        title = context.getString(R.string.post_export_doc_title),
        commentsTitle = context.getString(R.string.post_export_comments_title),
        pageFormat = context.getString(R.string.post_export_page_fmt),
        truncated = context.getString(R.string.post_export_truncated),
        printJob = context.getString(R.string.post_export_print_job),
    )

    fun renderPdf(labels: PostExportLabels, data: PostExportData): RenderedPdf {
        val contentWidth = (PDF_PAGE_WIDTH - 2 * PDF_MARGIN).toFloat()
        val ops = buildOps(
            labels = labels,
            data = data,
            scale = 1f,
            contentWidth = contentWidth,
            maxImageHeight = 300f,
            maxContentHeight = null,
        )
        val document = PdfDocument()
        val footerPaint = textPaint(9f, Color.GRAY, bold = false)
        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = page.canvas
        var y = PDF_MARGIN

        fun finishPage(target: PdfDocument.Page, targetCanvas: Canvas, number: Int) {
            targetCanvas.drawText(
                String.format(labels.pageFormat, number),
                PDF_MARGIN,
                PDF_PAGE_HEIGHT - PDF_MARGIN / 2f,
                footerPaint,
            )
            document.finishPage(target)
        }

        ops.forEach { op ->
            if (y + op.height > PDF_PAGE_HEIGHT - PDF_MARGIN && y > PDF_MARGIN) {
                finishPage(page, canvas, pageNumber)
                pageNumber += 1
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                y = PDF_MARGIN
            }
            op.draw(canvas, PDF_MARGIN, y)
            y += op.height
        }
        finishPage(page, canvas, pageNumber)

        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return RenderedPdf(out.toByteArray(), pageNumber)
    }

    fun renderPng(labels: PostExportLabels, data: PostExportData): ByteArray {
        val contentWidth = (PNG_WIDTH - 2 * PNG_MARGIN).toFloat()
        val ops = buildOps(
            labels = labels,
            data = data,
            scale = 2.4f,
            contentWidth = contentWidth,
            maxImageHeight = 760f,
            maxContentHeight = PNG_MAX_CONTENT_HEIGHT,
        )
        val height = (PNG_MARGIN * 2 + ops.sumOf { it.height.toDouble() }).toInt()
        val bitmap = Bitmap.createBitmap(PNG_WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        var y = PNG_MARGIN
        ops.forEach { op ->
            op.draw(canvas, PNG_MARGIN, y)
            y += op.height
        }
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    /** Starts the system print flow. Returns the rendered page count, or null if printing is unavailable. */
    fun print(
        context: Context,
        labels: PostExportLabels,
        rendered: RenderedPdf,
    ): Boolean {
        val activity = context.findActivity() ?: return false
        val manager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val bytes = rendered.bytes
        val pageCount = rendered.pageCount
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
                val info = PrintDocumentInfo.Builder("pocket_weibo_post.pdf")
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

    private data class DrawOp(val height: Float, val draw: (Canvas, Float, Float) -> Unit)

    private fun textPaint(size: Float, color: Int, bold: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        isFakeBoldText = bold
    }

    private fun buildOps(
        labels: PostExportLabels,
        data: PostExportData,
        scale: Float,
        contentWidth: Float,
        maxImageHeight: Float,
        maxContentHeight: Float?,
    ): List<DrawOp> {
        val ops = mutableListOf<DrawOp>()
        val titlePaint = textPaint(18f * scale, Color.rgb(0x22, 0x22, 0x22), bold = true)
        val bodyPaint = textPaint(13f * scale, Color.rgb(0x22, 0x22, 0x22), bold = false)
        val metaPaint = textPaint(11f * scale, Color.GRAY, bold = false)
        val commentPaint = textPaint(12f * scale, Color.rgb(0x33, 0x33, 0x33), bold = false)
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }
        var used = 0f
        var truncated = false

        fun add(op: DrawOp) {
            if (maxContentHeight != null && used + op.height > maxContentHeight) {
                truncated = true
                return
            }
            ops += op
            used += op.height
        }

        fun textOps(text: String, paint: TextPaint): List<DrawOp> {
            if (text.isBlank()) return emptyList()
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth.toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.12f)
                .setIncludePad(false)
                .build()
            return (0 until layout.lineCount).map { index ->
                val start = layout.getLineStart(index)
                val end = layout.getLineEnd(index)
                val baselineOffset = -layout.getLineAscent(index)
                val lineHeight = (layout.getLineBottom(index) - layout.getLineTop(index)).toFloat()
                DrawOp(lineHeight) { canvas, x, y ->
                    canvas.drawText(text, start, end, x, y + baselineOffset, paint)
                }
            }
        }

        fun addParagraph(text: String, paint: TextPaint) {
            textOps(text, paint).forEach { add(it) }
        }

        fun addGap(height: Float) {
            add(DrawOp(height) { _, _, _ -> Unit })
        }

        addParagraph(labels.title, titlePaint)
        addGap(8f * scale)
        addParagraph(data.author, bodyPaint)
        addParagraph(data.time, metaPaint)
        add(DrawOp(8f * scale) { canvas, x, y ->
            canvas.drawLine(x, y + 4f * scale, x + contentWidth, y + 4f * scale, dividerPaint)
        })
        addGap(8f * scale)
        addParagraph(data.body, bodyPaint)

        data.images.forEach { file ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@forEach
            val fit = minOf(contentWidth / bounds.outWidth, maxImageHeight / bounds.outHeight)
            val dstWidth = bounds.outWidth * fit
            val dstHeight = bounds.outHeight * fit
            addGap(10f * scale)
            add(DrawOp(dstHeight) { canvas, x, y ->
                decodeScaled(file, dstWidth, dstHeight)?.let { bitmap ->
                    canvas.drawBitmap(bitmap, null, RectF(x, y, x + dstWidth, y + dstHeight), null)
                    bitmap.recycle()
                }
            })
        }

        if (data.comments.isNotEmpty()) {
            addGap(16f * scale)
            addParagraph(labels.commentsTitle, titlePaint)
            data.comments.forEach { comment ->
                addGap(10f * scale)
                addParagraph("${comment.author}  ${comment.time}", metaPaint)
                addParagraph(comment.body, commentPaint)
            }
        }

        if (truncated) {
            ops.addAll(textOps(labels.truncated, metaPaint))
        }
        return ops
    }

    private fun decodeScaled(file: File, targetWidth: Float, targetHeight: Float): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sampleSize = minOf(
            bounds.outWidth / targetWidth,
            bounds.outHeight / targetHeight,
        ).toInt().coerceAtLeast(1)
        return BitmapFactory.decodeFile(
            file.path,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        )
    }
}
