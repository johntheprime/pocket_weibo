package com.pocketweibo.ui.screens.detail

import android.graphics.Bitmap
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val PaperBorder = Color(0xFFE4DED4)

private sealed interface PreviewLoad {
    object Loading : PreviewLoad
    data class Ready(val bitmap: Bitmap) : PreviewLoad
    object Failed : PreviewLoad
}

/**
 * F-091 / F-092: full-screen preview for a rendered post export (PNG long image or paginated
 * PDF), with a share action that writes a timestamped file and an in-preview customization
 * sheet that re-renders the preview whenever a setting changes.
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
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    color = WeiboOrange,
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = stringResource(R.string.post_export_preview_generating),
                    fontSize = 15.sp,
                    color = GrayMiddle,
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
        Surface(modifier = Modifier.fillMaxSize(), color = Background) {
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
                                tint = WeiboOrange,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    },
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (preview) {
                        is PostExportPreview.Png -> PngPreview(preview)
                        is PostExportPreview.Pdf -> PdfPreview(preview)
                    }
                    if (refreshing) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter),
                            color = WeiboOrange,
                        )
                    }
                }
                Surface(color = Color.White) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showStyleSheet = true },
                            modifier = Modifier.height(44.dp),
                        ) {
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
                                .height(44.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WeiboOrange,
                                contentColor = Color.White,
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
                                fontWeight = FontWeight.Medium,
                            )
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
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.post_export_preview_style_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1F2328),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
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
                        .border(1.dp, PaperBorder),
                )
            }
        }
    }
}

@Composable
private fun PdfPreview(preview: PostExportPreview.Pdf) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                        .border(1.dp, PaperBorder),
                )
            }
        }
        Text(
            text = stringResource(R.string.post_export_page_fmt, pageIndex + 1, pageCount),
            fontSize = 12.sp,
            color = GrayMiddle,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun PreviewPlaceholder(
    modifier: Modifier,
    showProgress: Boolean = true,
) {
    Box(
        modifier = modifier.background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        if (showProgress) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
                color = WeiboOrange,
            )
        } else {
            Text(
                text = stringResource(R.string.post_export_failed),
                fontSize = 13.sp,
                color = GrayMiddle,
            )
        }
    }
}
