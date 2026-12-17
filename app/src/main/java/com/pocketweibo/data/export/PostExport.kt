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
import com.pocketweibo.ui.util.findActivity
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min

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

/** F-090: user-controlled branding in the exported document. */
data class PostExportOptions(
    val headerAppName: Boolean,
    val footerAppName: Boolean,
)

data class PostExportLabels(
    val headerAppName: String?,
    val footerAppName: String?,
    val commentsTitle: String,
    val pageFormat: String,
    val truncated: String,
    val printJob: String,
)

data class RenderedPdf(val bytes: ByteArray, val pageCount: Int)

/**
 * Renders one post as a warm-paper, editorial-style PDF or tall PNG, or sends it to the system
 * print service. All formats share the same measured ops so print preview matches the PDF.
 */
object PostExport {
    const val PDF_MIME = "application/pdf"
    const val PNG_MIME = "image/png"

    // Logical page units are PDF points; PNG uses the same coordinates scaled to 1080 px wide.
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val LEFT = 40f
    private const val RIGHT = (PAGE_WIDTH - 40).toFloat()
    private const val CONTENT_WIDTH = RIGHT - LEFT
    private const val TOP = 40f
    private const val BOTTOM = 806f
    private const val FOOTER_RULE_Y = 812f
    private const val FOOTER_BASELINE = 825f
    private const val PNG_WIDTH = 1080
    private const val PNG_SCALE = PNG_WIDTH / PAGE_WIDTH.toFloat()
    private const val PNG_MAX_HEIGHT = 12_000
    private const val IMAGE_MAX_HEIGHT = 260f

    private val PAPER = Color.parseColor("#FFFCF7")
    private val INK = Color.parseColor("#1F2328")
    private val SECONDARY = Color.parseColor("#5B6470")
    private val MUTED = Color.parseColor("#6B7280")
    private val ACCENT = Color.parseColor("#B93F13")
    private val ACCENT_SOFT = Color.parseColor("#FBEDE6")
    private val DIVIDER = Color.parseColor("#E4DED4")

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
        val ops = buildOps(labels, data, maxContentHeight = null)
        val pages = paginate(ops)
        val document = PdfDocument()
        val pagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAPER
            style = Paint.Style.FILL
        }
        val rulePaint = rulePaint(0.5f)
        val footerPaint = textPaint(8f, MUTED, bold = false)

        pages.forEachIndexed { index, range ->
            val page = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create(),
            )
            val canvas = page.canvas
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), pagePaint)
            var y = TOP
            for (i in range) {
                ops[i].draw(canvas, LEFT, y)
                y += ops[i].height
            }
            canvas.drawLine(LEFT, FOOTER_RULE_Y, RIGHT, FOOTER_RULE_Y, rulePaint)
            labels.footerAppName?.let { canvas.drawText(it, LEFT, FOOTER_BASELINE, footerPaint) }
            val pageNumber = String.format(labels.pageFormat, index + 1, pages.size)
            canvas.drawText(
                pageNumber,
                RIGHT - footerPaint.measureText(pageNumber),
                FOOTER_BASELINE,
                footerPaint,
            )
            document.finishPage(page)
        }

        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return RenderedPdf(out.toByteArray(), pages.size)
    }

    fun renderPng(labels: PostExportLabels, data: PostExportData): ByteArray {
        val reserve = if (labels.footerAppName == null) 22f else 34f
        val maxLogicalHeight = PNG_MAX_HEIGHT / PNG_SCALE
        val ops = buildOps(
            labels,
            data,
            maxContentHeight = maxLogicalHeight - TOP - reserve - 26f,
        )
        val contentHeight = ops.sumOf { it.height.toDouble() }.toFloat()
        val logicalHeight = min(maxLogicalHeight, TOP + contentHeight + reserve)
        val bitmapHeight = ceil(logicalHeight * PNG_SCALE).toInt().coerceAtMost(PNG_MAX_HEIGHT)
        val bitmap = Bitmap.createBitmap(PNG_WIDTH, bitmapHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(PAPER)
        canvas.save()
        canvas.scale(PNG_SCALE, PNG_SCALE)
        var y = TOP
        ops.forEach { op ->
            op.draw(canvas, LEFT, y)
            y += op.height
        }
        labels.footerAppName?.let {
            canvas.drawText(it, LEFT, logicalHeight - 12f, textPaint(8f, MUTED, bold = false))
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

    private data class DrawOp(
        val height: Float,
        val draw: (Canvas, Float, Float) -> Unit,
        val groupId: Int = -1,
    )

    private fun textPaint(size: Float, color: Int, bold: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun rulePaint(width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = DIVIDER
        strokeWidth = width
    }

    private fun fillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    /** Keeps ops with the same non-negative group id on one page (comment rows, etc.). */
    private fun paginate(ops: List<DrawOp>): List<IntRange> {
        val pages = mutableListOf<IntRange>()
        var start = 0
        var y = TOP
        var i = 0
        while (i < ops.size) {
            val groupId = ops[i].groupId
            var groupEnd = i + 1
            if (groupId >= 0) {
                while (groupEnd < ops.size && ops[groupEnd].groupId == groupId) groupEnd++
            }
            val blockHeight = (i until groupEnd).sumOf { ops[it].height.toDouble() }.toFloat()
            if (y + blockHeight > BOTTOM && y > TOP + 0.5f) {
                pages += start until i
                start = i
                y = TOP
                continue
            }
            y += ops[i].height
            i++
        }
        pages += start until ops.size
        return pages.filter { it.first < it.last }.ifEmpty { listOf(0 until 0) }
    }

    private fun buildOps(
        labels: PostExportLabels,
        data: PostExportData,
        maxContentHeight: Float?,
    ): List<DrawOp> {
        val ops = mutableListOf<DrawOp>()
        val rule = rulePaint(0.75f)
        val headerPaint = textPaint(9f, ACCENT, bold = true)
        val authorPaint = textPaint(16f, INK, bold = true)
        val metaPaint = textPaint(9.5f, SECONDARY, bold = false)
        val bodyPaint = textPaint(12f, INK, bold = false)
        val sectionPaint = textPaint(10.5f, ACCENT, bold = true)
        val commentAuthorPaint = textPaint(10.5f, INK, bold = true)
        val commentTimePaint = textPaint(8.5f, SECONDARY, bold = false)
        val commentBodyPaint = textPaint(10.5f, INK, bold = false)
        val truncationPaint = textPaint(9f, ACCENT, bold = true)
        val accentFill = fillPaint(ACCENT)
        val bannerFill = fillPaint(ACCENT_SOFT)

        var used = 0f
        var truncated = false
        var nextGroup = 1

        fun add(op: DrawOp) {
            if (maxContentHeight != null && used + op.height > maxContentHeight) {
                truncated = true
                return
            }
            ops += op
            used += op.height
        }

        fun addGap(height: Float, groupId: Int = -1) {
            add(DrawOp(height, { _, _, _ -> Unit }, groupId))
        }

        fun textOps(
            text: String,
            paint: TextPaint,
            spacing: Float,
            width: Float = CONTENT_WIDTH,
            dx: Float = 0f,
            alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
            groupId: Int = -1,
        ): List<DrawOp> {
            if (text.isBlank()) return emptyList()
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
                .setAlignment(alignment)
                .setLineSpacing(0f, spacing)
                .setIncludePad(false)
                .build()
            return (0 until layout.lineCount).map { index ->
                val start = layout.getLineStart(index)
                val end = layout.getLineEnd(index)
                val baselineOffset = -layout.getLineAscent(index)
                val lineHeight = (layout.getLineBottom(index) - layout.getLineTop(index)).toFloat()
                DrawOp(lineHeight, { canvas, x, y ->
                    canvas.drawText(text, start, end, x + dx, y + baselineOffset, paint)
                }, groupId)
            }
        }

        fun addText(
            text: String,
            paint: TextPaint,
            spacing: Float,
            width: Float = CONTENT_WIDTH,
            dx: Float = 0f,
            alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
            groupId: Int = -1,
        ) {
            textOps(text, paint, spacing, width, dx, alignment, groupId).forEach { add(it) }
        }

        // Brand eyebrow: page 1 / top of the long image only, never larger than the content.
        labels.headerAppName?.let { name ->
            val baselineOffset = -headerPaint.fontMetrics.ascent
            add(DrawOp(36f, { canvas, x, y ->
                canvas.drawText(name, x, y + baselineOffset, headerPaint)
                canvas.drawLine(x, y + 24f, x + CONTENT_WIDTH, y + 24f, rule)
            }))
        }

        val authorBaseline = -authorPaint.fontMetrics.ascent
        add(DrawOp(24f, { canvas, x, y ->
            canvas.drawRect(x, y + 2f, x + 3f, y + 22f, accentFill)
            canvas.drawText(data.author, x + 13f, y + authorBaseline, authorPaint)
        }))
        addText(data.time, metaPaint, 1.35f, dx = 13f)
        addGap(10f)
        addText(data.body, bodyPaint, 1.55f)

        if (data.images.isNotEmpty()) {
            addGap(16f)
            data.images.forEachIndexed { index, file ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.path, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@forEachIndexed
                val fit = min(CONTENT_WIDTH / bounds.outWidth, IMAGE_MAX_HEIGHT / bounds.outHeight)
                val dstWidth = bounds.outWidth * fit
                val dstHeight = bounds.outHeight * fit
                if (index > 0) addGap(12f)
                add(DrawOp(dstHeight, { canvas, x, y ->
                    drawImage(canvas, file, x, y, dstWidth, dstHeight)
                }))
            }
            addGap(20f)
        }

        if (data.comments.isNotEmpty()) {
            add(DrawOp(1f, { canvas, x, y ->
                canvas.drawLine(x, y + 0.5f, x + CONTENT_WIDTH, y + 0.5f, rule)
            }))
            addGap(14f)
            addText(labels.commentsTitle, sectionPaint, 1.3f)
            addGap(10f)
            data.comments.forEach { comment ->
                val group = nextGroup++
                val authorMetaBaseline = -commentAuthorPaint.fontMetrics.ascent
                val timeBaseline = -commentTimePaint.fontMetrics.ascent
                add(DrawOp(14f, { canvas, x, y ->
                    canvas.drawText(comment.author, x, y + authorMetaBaseline, commentAuthorPaint)
                    val time = comment.time
                    val timeX = x + CONTENT_WIDTH - 120f - commentTimePaint.measureText(time)
                    canvas.drawText(time, timeX, y + timeBaseline, commentTimePaint)
                }, group))
                addText(comment.body, commentBodyPaint, 1.45f, groupId = group)
                addGap(8f, group)
                add(DrawOp(0.5f, { canvas, x, y ->
                    canvas.drawLine(x, y, x + CONTENT_WIDTH, y, rulePaint(0.5f))
                }, group))
                addGap(8f, group)
            }
        }

        if (truncated) {
            ops += DrawOp(26f, { canvas, x, y ->
                canvas.drawRoundRect(RectF(x, y, x + CONTENT_WIDTH, y + 24f), 6f, 6f, bannerFill)
                canvas.drawText(labels.truncated, x + 10f, y + 16f, truncationPaint)
            })
        }
        return ops
    }

    private fun drawImage(
        canvas: Canvas,
        file: File,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
    ) {
        val bitmap = decodeScaled(file, width, height) ?: return
        val rect = RectF(x, y, x + width, y + height)
        val path = Path().apply { addRoundRect(rect, 8f, 8f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)
        canvas.drawBitmap(bitmap, null, rect, null)
        canvas.restore()
        canvas.drawRoundRect(rect, 8f, 8f, rulePaint(0.5f))
        bitmap.recycle()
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
