package com.pocketweibo.ui.screens.detail

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketweibo.R
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.data.export.PostExportFormat
import com.pocketweibo.data.export.PostExportPreview
import com.pocketweibo.data.export.PostExportPreviewState
import com.pocketweibo.data.export.decodePngPreview
import com.pocketweibo.data.export.renderPdfPreviewPage
import com.pocketweibo.ui.components.ExportOptionsContent
import com.pocketweibo.ui.components.ExportSettingsUi
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.PocketTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private sealed interface PreviewLoad {
    object Loading : PreviewLoad
    data class Ready(val bitmap: Bitmap) : PreviewLoad
    object Failed : PreviewLoad
}

/**
 * F-091 / F-092 / F-111: full-screen preview for a rendered post export (PNG long image or
 * paginated PDF), fully theme-aware, with a compact action bar and a live customization sheet
 * that re-renders the preview whenever a setting changes.
 */
@Composable
fun PostExportPreviewDialog(
    state: PostExportPreviewState?,
    settings: ExportSettingsUi,
    refreshing: Boolean,
    onHeaderAppNameChange: (Boolean) -> Unit,
    onFooterAppNameChange: (Boolean) -> Unit,
    onShowAuthorChange: (Boolean) -> Unit,
    onTimeFormatChange: (ExportTimeFormat) -> Unit,
    onPngResolutionChange: (PngResolution) -> Unit,
    onDismiss: () -> Unit,
    onShare: (PostExportFormat, ByteArray) -> Unit,
) {
    when (state) {
        null -> Unit
        is PostExportPreviewState.Loading -> PreviewLoadingDialog()
        is PostExportPreviewState.Ready -> PreviewContentDialog(
            state = state,
            settings = settings,
            refreshing = refreshing,
            onHeaderAppNameChange = onHeaderAppNameChange,
            onFooterAppNameChange = onFooterAppNameChange,
            onShowAuthorChange = onShowAuthorChange,
            onTimeFormatChange = onTimeFormatChange,
            onPngResolutionChange = onPngResolutionChange,
            onDismiss = onDismiss,
            onShare = onShare,
        )
    }
}

@Composable
private fun PreviewLoadingDialog() {
    val colors = PocketTheme.colors
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.divider),
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = colors.accent,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = stringResource(R.string.post_export_preview_generating),
                    fontSize = 15.sp,
                    color = colors.textPrimary,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreviewContentDialog(
    state: PostExportPreviewState.Ready,
    settings: ExportSettingsUi,
    refreshing: Boolean,
    onHeaderAppNameChange: (Boolean) -> Unit,
    onFooterAppNameChange: (Boolean) -> Unit,
    onShowAuthorChange: (Boolean) -> Unit,
    onTimeFormatChange: (ExportTimeFormat) -> Unit,
    onPngResolutionChange: (PngResolution) -> Unit,
    onDismiss: () -> Unit,
    onShare: (PostExportFormat, ByteArray) -> Unit,
) {
    val colors = PocketTheme.colors
    val preview = state.preview
    var showStyleSheet by remember { mutableStateOf(false) }
    DisposableEffect(preview) {
        onDispose {
            if (preview is PostExportPreview.Pdf) preview.cleanup()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                WeiboTitleBar(
                    title = stringResource(R.string.post_export_preview_title) +
                        " · " + state.format.extension.uppercase(Locale.ROOT),
                    leftIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.post_export_preview_close),
                                tint = colors.accent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    },
                )
                Divider(thickness = 0.5.dp, color = colors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.accentSoft,
                    ) {
                        Text(
                            text = stringResource(
                                if (state.format == PostExportFormat.PNG) {
                                    R.string.post_export_preview_format_png
                                } else {
                                    R.string.post_export_preview_format_pdf
                                }
                            ),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.post_export_preview_live_hint),
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ZoomablePreview(
                        resetKey = preview,
                        modifier = Modifier.fillMaxSize(),
                    ) { zoomed ->
                        when (preview) {
                            is PostExportPreview.Png -> PngPreview(preview)
                            is PostExportPreview.Pdf -> PdfPreview(preview, scrollEnabled = !zoomed)
                        }
                    }
                    if (refreshing) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter),
                            color = colors.accent,
                            trackColor = colors.accentSoft,
                        )
                    }
                }
                Surface(color = colors.surface) {
                    Column {
                        Divider(thickness = 0.5.dp, color = colors.divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { showStyleSheet = true },
                                modifier = Modifier.height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.divider),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colors.textPrimary,
                                    containerColor = colors.surface,
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.post_export_preview_customize),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            Button(
                                onClick = { onShare(state.format, preview.bytes) },
                                enabled = !refreshing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.post_export_preview_share),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compose the sheet inside the full-screen dialog's content. When it lived outside,
        // its separate window opened behind the preview and Customize appeared to do nothing.
        if (showStyleSheet) {
            ModalBottomSheet(
                onDismissRequest = { showStyleSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = colors.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.post_export_preview_style_title),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = stringResource(R.string.post_export_preview_live_hint),
                                fontSize = 12.sp,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        IconButton(onClick = { showStyleSheet = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.close_cd),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    ExportOptionsContent(
                        settings = settings,
                        showResolution = state.format == PostExportFormat.PNG,
                        onHeaderAppNameChange = onHeaderAppNameChange,
                        onFooterAppNameChange = onFooterAppNameChange,
                        onShowAuthorChange = onShowAuthorChange,
                        onTimeFormatChange = onTimeFormatChange,
                        onPngResolutionChange = onPngResolutionChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun PngPreview(preview: PostExportPreview.Png) {
    val colors = PocketTheme.colors
    val load by produceState<PreviewLoad>(initialValue = PreviewLoad.Loading, preview.bytes) {
        value = withContext(Dispatchers.IO) {
            decodePngPreview(preview.bytes)
                ?.let { PreviewLoad.Ready(it) }
                ?: PreviewLoad.Failed
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (val current = load) {
            is PreviewLoad.Loading -> PreviewPlaceholder(Modifier.fillMaxWidth().height(360.dp))
            is PreviewLoad.Failed -> PreviewPlaceholder(
                Modifier.fillMaxWidth().height(360.dp),
                showProgress = false,
            )
            is PreviewLoad.Ready -> {
                val bitmap = current.bitmap
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.post_export_preview_title),
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat())
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, colors.divider, RoundedCornerShape(6.dp)),
                )
            }
        }
    }
}

@Composable
private fun PdfPreview(preview: PostExportPreview.Pdf, scrollEnabled: Boolean) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = scrollEnabled,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items((0 until preview.pageCount).toList()) { index ->
            PdfPagePreview(
                file = preview.previewFile,
                pageIndex = index,
                pageCount = preview.pageCount,
            )
        }
    }
}

@Composable
private fun PdfPagePreview(file: File, pageIndex: Int, pageCount: Int) {
    val colors = PocketTheme.colors
    val load by produceState<PreviewLoad>(
        initialValue = PreviewLoad.Loading,
        file,
        pageIndex,
    ) {
        value = withContext(Dispatchers.IO) {
            renderPdfPreviewPage(file, pageIndex)
                ?.let { PreviewLoad.Ready(it) }
                ?: PreviewLoad.Failed
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        when (val current = load) {
            is PreviewLoad.Loading -> PreviewPlaceholder(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(595f / 842f)
            )
            is PreviewLoad.Failed -> PreviewPlaceholder(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(595f / 842f),
                showProgress = false,
            )
            is PreviewLoad.Ready -> {
                val bitmap = current.bitmap
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(
                        R.string.post_export_page_fmt,
                        pageIndex + 1,
                        pageCount,
                    ),
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat())
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, colors.divider, RoundedCornerShape(6.dp)),
                )
            }
        }
        Text(
            text = stringResource(R.string.post_export_page_fmt, pageIndex + 1, pageCount),
            fontSize = 12.sp,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun PreviewPlaceholder(
    modifier: Modifier,
    showProgress: Boolean = true,
) {
    val colors = PocketTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceMuted),
        contentAlignment = Alignment.Center,
    ) {
        if (showProgress) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
                color = colors.accent,
            )
        } else {
            Text(
                text = stringResource(R.string.post_export_failed),
                fontSize = 13.sp,
                color = colors.textSecondary,
            )
        }
    }
}
