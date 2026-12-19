package com.pocketweibo.data.export

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import kotlin.math.min

internal object PostExportRenderer {
// Logical page units are PDF points; PNG uses the same coordinates scaled to its pixel width.
const val PAGE_WIDTH = 595
const val PAGE_HEIGHT = 842
const val LEFT = 40f
const val RIGHT = (PAGE_WIDTH - 40).toFloat()
const val CONTENT_WIDTH = RIGHT - LEFT
const val TOP = 40f
const val BOTTOM = 806f
const val FOOTER_RULE_Y = 812f
const val FOOTER_BASELINE = 825f
const val PNG_MAX_HEIGHT = 12_000
// Memory guard: ARGB_8888 bitmap stays under ~96 MB even for long posts at 2160 px.
const val PNG_MAX_PIXELS = 24_000_000L
const val IMAGE_MAX_HEIGHT = 260f

val PAPER = Color.parseColor("#FFFCF7")
val INK = Color.parseColor("#1F2328")
val SECONDARY = Color.parseColor("#5B6470")
val ACCENT = Color.parseColor("#B93F13")
val ACCENT_SOFT = Color.parseColor("#FBEDE6")
val DIVIDER = Color.parseColor("#E4DED4")

internal data class DrawOp(
    val height: Float,
    val draw: (Canvas, Float, Float) -> Unit,
    val groupId: Int = -1,
)

internal fun textPaint(size: Float, color: Int, bold: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = size
    this.color = color
    typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
}

internal fun rulePaint(width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = DIVIDER
    strokeWidth = width
}

internal fun fillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color
    style = Paint.Style.FILL
}

/** Keeps ops with the same non-negative group id on one page (comment rows, etc.). */
internal fun paginate(ops: List<DrawOp>): List<IntRange> {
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

internal fun buildOps(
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

internal fun drawImage(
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

internal fun decodeScaled(file: File, targetWidth: Float, targetHeight: Float): Bitmap? {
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
