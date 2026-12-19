package com.pocketweibo.data.export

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
