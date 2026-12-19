package com.pocketweibo.ui.screens.detail

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.export.PostExport
import com.pocketweibo.data.export.PostExportComment
import com.pocketweibo.data.export.PostExportData
import com.pocketweibo.data.export.PostExportFormat
import com.pocketweibo.data.export.PostExportOptions
import com.pocketweibo.data.export.PostExportPreview
import com.pocketweibo.data.export.PostExportPreviewState
import com.pocketweibo.ui.components.ExportSettingsUi
import com.pocketweibo.ui.util.formatExportCommentTime
import com.pocketweibo.ui.util.formatExportPostTime
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.util.postOrCommentBodyForDisplay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class PostDetailExportController(
    val settings: ExportSettingsUi,
    val previewState: PostExportPreviewState?,
    val refreshing: Boolean,
    val onHeaderAppNameChange: (Boolean) -> Unit,
    val onFooterAppNameChange: (Boolean) -> Unit,
    val onShowAuthorChange: (Boolean) -> Unit,
    val onTimeFormatChange: (ExportTimeFormat) -> Unit,
    val onPngResolutionChange: (PngResolution) -> Unit,
    val onDismissPreview: () -> Unit,
    val onShare: (PostExportFormat, ByteArray) -> Unit,
    val startExportPreview: (PostExportFormat) -> Unit,
    val printPostAsPdf: () -> Unit
)

@Composable
internal fun rememberPostDetailExportController(
    context: Context,
    app: PocketWeiboApp,
    post: PostWithIdentity?,
    visibleComments: List<CommentWithIdentity>
): PostDetailExportController {
    val scope = rememberCoroutineScope()
    // F-090/F-091/F-092: export customization follows app settings and refreshes the preview live.
    val exportHeaderName by UiPreferences.exportHeaderAppNameFlow(app)
        .collectAsStateWithLifecycle(initialValue = true)
    val exportFooterName by UiPreferences.exportFooterAppNameFlow(app)
        .collectAsStateWithLifecycle(initialValue = false)
    val exportShowAuthor by UiPreferences.exportShowAuthorFlow(app)
        .collectAsStateWithLifecycle(initialValue = true)
    val exportTimeFormat by UiPreferences.exportTimeFormatFlow(app)
        .collectAsStateWithLifecycle(initialValue = ExportTimeFormat.DEFAULT)
    val exportPngResolution by UiPreferences.exportPngResolutionFlow(app)
        .collectAsStateWithLifecycle(initialValue = PngResolution.DEFAULT)
    val exportSettings = ExportSettingsUi(
        headerAppName = exportHeaderName,
        footerAppName = exportFooterName,
        showAuthor = exportShowAuthor,
        timeFormat = exportTimeFormat,
        pngResolution = exportPngResolution,
    )
    val exportLabels = remember(context, exportHeaderName, exportFooterName) {
        PostExport.labels(
            context,
            PostExportOptions(exportHeaderName, exportFooterName),
        )
    }
    var exportFormat by remember { mutableStateOf<PostExportFormat?>(null) }
    var exportPreviewState by remember { mutableStateOf<PostExportPreviewState?>(null) }
    var exportRefreshing by remember { mutableStateOf(false) }

    fun currentExportData(): PostExportData? {
        val current = post ?: return null
        return PostExportData(
            author = if (exportShowAuthor) {
                context.identityDisplayName(current.identityName)
            } else {
                ""
            },
            time = context.resources.formatExportPostTime(current.createdAt, exportTimeFormat),
            body = current.content,
            images = PostAttachmentStorage.parseStoredPaths(current.imageUris)
                .map { PostAttachmentStorage.fileForRelativePath(context, it) }
                .filter { it.exists() },
            comments = visibleComments.map { comment ->
                PostExportComment(
                    author = context.identityDisplayName(comment.identityName),
                    time = context.resources.formatExportCommentTime(comment.createdAt, exportTimeFormat),
                    body = postOrCommentBodyForDisplay(
                        comment.content,
                        comment.audioPath,
                        context.getString(R.string.comment_body_voice_only),
                    ),
                )
            },
        )
    }

    fun showExportFailure() {
        Toast.makeText(
            context,
            context.getString(R.string.post_export_failed),
            Toast.LENGTH_SHORT,
        ).show()
    }

    fun startExportPreview(format: PostExportFormat) {
        exportRefreshing = false
        exportFormat = format
        exportPreviewState = PostExportPreviewState.Loading(format)
    }

    // Renders the preview whenever the export starts or any customization option changes, so
    // the preview always reflects the latest persisted settings without a round trip.
    LaunchedEffect(
        exportFormat,
        exportPreviewState == null,
        exportHeaderName,
        exportFooterName,
        exportShowAuthor,
        exportTimeFormat,
        exportPngResolution,
        post,
        visibleComments,
    ) {
        val format = exportFormat ?: return@LaunchedEffect
        val data = currentExportData() ?: return@LaunchedEffect
        val currentState = exportPreviewState
        if (currentState is PostExportPreviewState.Loading) {
            exportRefreshing = false
        } else {
            exportRefreshing = true
        }
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                when (format) {
                    PostExportFormat.PDF -> {
                        val pdf = PostExport.renderPdf(exportLabels, data)
                        PostExportPreview.Pdf(
                            bytes = pdf.bytes,
                            previewFile = PostExport.writePreviewPdf(context, pdf.bytes),
                            pageCount = pdf.pageCount,
                        )
                    }
                    PostExportFormat.PNG -> PostExportPreview.Png(
                        PostExport.renderPng(exportLabels, data, exportPngResolution),
                    )
                }
            }.getOrElse { error ->
                if (error is CancellationException) throw error
                null
            }
        }
        exportRefreshing = false
        if (rendered == null) {
            exportFormat = null
            exportPreviewState = null
            showExportFailure()
        } else {
            exportPreviewState = PostExportPreviewState.Ready(format, rendered)
        }
    }

    fun sharePreview(format: PostExportFormat, bytes: ByteArray) {
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    PostExport.writeExportFile(context, format.extension, bytes)
                }.getOrNull()
            }
            if (file == null) {
                showExportFailure()
                return@launch
            }
            runCatching {
                PostExport.shareFile(
                    context,
                    file,
                    format.mimeType,
                    context.getString(R.string.post_export_share_title),
                    context.getString(R.string.post_export_share_subject),
                )
            }.onFailure { showExportFailure() }
        }
    }

    fun printPostAsPdf() {
        val data = currentExportData() ?: return
        scope.launch {
            val rendered = withContext(Dispatchers.IO) {
                runCatching { PostExport.renderPdf(exportLabels, data) }.getOrNull()
            }
            val started = rendered != null && PostExport.print(context, exportLabels, rendered)
            if (!started) showExportFailure()
        }
    }

    return PostDetailExportController(
        settings = exportSettings,
        previewState = exportPreviewState,
        refreshing = exportRefreshing,
        onHeaderAppNameChange = { value ->
            scope.launch { UiPreferences.setExportHeaderAppName(app, value) }
        },
        onFooterAppNameChange = { value ->
            scope.launch { UiPreferences.setExportFooterAppName(app, value) }
        },
        onShowAuthorChange = { value ->
            scope.launch { UiPreferences.setExportShowAuthor(app, value) }
        },
        onTimeFormatChange = { value ->
            scope.launch { UiPreferences.setExportTimeFormat(app, value) }
        },
        onPngResolutionChange = { value ->
            scope.launch { UiPreferences.setExportPngResolution(app, value) }
        },
        onDismissPreview = {
            exportFormat = null
            exportPreviewState = null
            exportRefreshing = false
        },
        onShare = { format, bytes -> sharePreview(format, bytes) },
        startExportPreview = { format -> startExportPreview(format) },
        printPostAsPdf = { printPostAsPdf() },
    )
}
