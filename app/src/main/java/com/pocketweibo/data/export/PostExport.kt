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

/** F-092: configurable export timestamp style; [HIDDEN] drops timestamps entirely. */
enum class ExportTimeFormat(val storageValue: String) {
    FULL("full"),
    DATE_ONLY("date"),
    TIME_ONLY("time"),
    HIDDEN("hidden");

    companion object {
        val DEFAULT = FULL

        fun fromStorage(value: String?): ExportTimeFormat =
            entries.firstOrNull { it.storageValue == value } ?: DEFAULT
    }
}

/** F-090 / F-092: user-controlled content and branding in the exported document. */
data class PostExportOptions(
    val headerAppName: Boolean,
    val footerAppName: Boolean,
    val showAuthor: Boolean = true,
    val timeFormat: ExportTimeFormat = ExportTimeFormat.DEFAULT,
)

/** Configurable PNG long-image width; PDF output stays vector and scale-independent. */
enum class PngResolution(val widthPx: Int, val storageValue: String) {
    STANDARD(1080, "1080"),
    HIGH(1620, "1620"),
    ULTRA(2160, "2160");

    companion object {
        val DEFAULT = ULTRA

        fun fromStorage(value: String?): PngResolution =
            entries.firstOrNull { it.storageValue == value } ?: DEFAULT
    }
}

/** Single-post export formats; also carries the MIME type and filename extension. */
enum class PostExportFormat(val extension: String, val mimeType: String) {
    PDF("pdf", PostExport.PDF_MIME),
    PNG("png", PostExport.PNG_MIME),
}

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

    // Logical page units are PDF points; PNG uses the same coordinates scaled to its pixel width.
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val LEFT = 40f
    private const val RIGHT = (PAGE_WIDTH - 40).toFloat()
    private const val CONTENT_WIDTH = RIGHT - LEFT
    private const val TOP = 40f
    private const val BOTTOM = 806f
    private const val FOOTER_RULE_Y = 812f
    private const val FOOTER_BASELINE = 825f
    private const val PNG_MAX_HEIGHT = 12_000
    // Memory guard: ARGB_8888 bitmap stays under ~96 MB even for long posts at 2160 px.
    private const val PNG_MAX_PIXELS = 24_000_000L
    private const val IMAGE_MAX_HEIGHT = 260f
    private const val EXPORT_FILE_PREFIX = "pocket_weibo_post"
    private const val PREVIEW_DIR = "export_preview"

    private val PAPER = Color.parseColor("#FFFCF7")
    private val INK = Color.parseColor("#1F2328")
    private val SECONDARY = Color.parseColor("#5B6470")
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
        // Decode attached photos at ~3x page points (~216 dpi) so printed PDFs stay sharp.
        val ops = buildOps(labels, data, maxContentHeight = null, pixelScale = 3f)
        val pages = paginate(ops)
        val document = PdfDocument()
        val pagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAPER
            style = Paint.Style.FILL
        }
        val rulePaint = rulePaint(0.5f)
        val footerPaint = textPaint(8f, SECONDARY, bold = false)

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

    fun renderPng(
        labels: PostExportLabels,
        data: PostExportData,
        resolution: PngResolution = PngResolution.DEFAULT,
    ): ByteArray {
        val scale = resolution.widthPx / PAGE_WIDTH.toFloat()
        val maxHeightPx = min(PNG_MAX_HEIGHT, (PNG_MAX_PIXELS / resolution.widthPx).toInt())
        val maxLogicalHeight = maxHeightPx / scale
        val reserve = if (labels.footerAppName == null) 22f else 34f
        val ops = buildOps(
            labels,
            data,
            maxContentHeight = maxLogicalHeight - TOP - reserve - 26f,
            pixelScale = scale,
        )
        val contentHeight = ops.sumOf { it.height.toDouble() }.toFloat()
        val logicalHeight = min(maxLogicalHeight, TOP + contentHeight + reserve)
        val bitmapHeight = ceil(logicalHeight * scale).toInt().coerceIn(1, maxHeightPx)
        val bitmap = Bitmap.createBitmap(resolution.widthPx, bitmapHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(PAPER)
        canvas.save()
        canvas.scale(scale, scale)
        var y = TOP
        ops.forEach { op ->
            op.draw(canvas, LEFT, y)
            y += op.height
        }
        labels.footerAppName?.let {
            canvas.drawText(
                it,
                LEFT,
                bitmapHeight / scale - 12f,
                textPaint(8f, SECONDARY, bold = false),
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
        pixelScale: Float = 1f,
    ): List<DrawOp> {
        val ops = mutableListOf<DrawOp>()
        val rule = rulePaint(0.75f)
        val headerPaint = textPaint(9f, ACCENT, bold = true)
        val authorPaint = textPaint(16f, INK, bold = true)
        val postTimePaint = textPaint(9f, SECONDARY, bold = false)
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

        // Author + clean, weekday-free timestamp. Right-align the date when it fits; otherwise
        // tuck it under the author name so long names never collide with the date. F-092: either
        // the author or the timestamp may be blank (hidden in export settings).
        val hasAuthor = data.author.isNotBlank()
        val hasTime = data.time.isNotBlank()
        val authorBaseline = -authorPaint.fontMetrics.ascent
        val postTimeBaseline = -postTimePaint.fontMetrics.ascent
        val authorWidth = authorPaint.measureText(data.author)
        val postTimeWidth = postTimePaint.measureText(data.time)
        val dateBesideAuthor = hasAuthor && hasTime &&
            13f + authorWidth + 16f + postTimeWidth <= CONTENT_WIDTH
        when {
            dateBesideAuthor -> {
                add(DrawOp(28f, { canvas, x, y ->
                    canvas.drawRect(x, y + 2f, x + 3f, y + 22f, accentFill)
                    canvas.drawText(data.author, x + 13f, y + authorBaseline, authorPaint)
                    canvas.drawText(
                        data.time,
                        x + CONTENT_WIDTH - postTimeWidth,
                        y + authorBaseline,
                        postTimePaint,
                    )
                }))
            }
            hasAuthor -> {
                add(DrawOp(28f, { canvas, x, y ->
                    canvas.drawRect(x, y + 2f, x + 3f, y + 22f, accentFill)
                    canvas.drawText(data.author, x + 13f, y + authorBaseline, authorPaint)
                }))
                if (hasTime) {
                    add(DrawOp(16f, { canvas, x, y ->
                        canvas.drawText(data.time, x + 13f, y + postTimeBaseline, postTimePaint)
                    }))
                }
            }
            hasTime -> {
                add(DrawOp(22f, { canvas, x, y ->
                    canvas.drawRect(x, y + 5f, x + 3f, y + 16f, accentFill)
                    canvas.drawText(data.time, x + 13f, y + 14f, postTimePaint)
                }))
            }
        }
        addGap(12f)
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
                    drawImage(canvas, file, x, y, dstWidth, dstHeight, pixelScale)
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
            addGap(12f)
            data.comments.forEachIndexed { index, comment ->
                val group = nextGroup++
                val commentAuthorBaseline = -commentAuthorPaint.fontMetrics.ascent
                val commentTimeBaseline = -commentTimePaint.fontMetrics.ascent
                val commentAuthorWidth = commentAuthorPaint.measureText(comment.author)
                val commentTimeWidth = commentTimePaint.measureText(comment.time)
                val hasCommentAuthor = comment.author.isNotBlank()
                val hasCommentTime = comment.time.isNotBlank()
                val timeBesideAuthor = hasCommentAuthor && hasCommentTime &&
                    commentAuthorWidth + 12f + commentTimeWidth <= CONTENT_WIDTH
                when {
                    timeBesideAuthor -> {
                        add(DrawOp(16f, { canvas, x, y ->
                            canvas.drawText(comment.author, x, y + commentAuthorBaseline, commentAuthorPaint)
                            canvas.drawText(
                                comment.time,
                                x + CONTENT_WIDTH - commentTimeWidth,
                                y + commentAuthorBaseline,
                                commentTimePaint,
                            )
                        }, group))
                    }
                    hasCommentAuthor -> {
                        add(DrawOp(16f, { canvas, x, y ->
                            canvas.drawText(comment.author, x, y + commentAuthorBaseline, commentAuthorPaint)
                        }, group))
                        if (hasCommentTime) {
                            add(DrawOp(14f, { canvas, x, y ->
                                canvas.drawText(comment.time, x, y + commentTimeBaseline, commentTimePaint)
                            }, group))
                        }
                    }
                    hasCommentTime -> {
                        add(DrawOp(14f, { canvas, x, y ->
                            canvas.drawText(comment.time, x, y + commentTimeBaseline, commentTimePaint)
                        }, group))
                    }
                }
                addText(comment.body, commentBodyPaint, 1.45f, groupId = group)
                if (index < data.comments.lastIndex) {
                    addGap(8f, group)
                    add(DrawOp(0.5f, { canvas, x, y ->
                        canvas.drawLine(x, y, x + CONTENT_WIDTH, y, rulePaint(0.5f))
                    }, group))
                    addGap(10f, group)
                }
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
        pixelScale: Float,
    ) {
        val bitmap = decodeScaled(file, width * pixelScale, height * pixelScale) ?: return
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
