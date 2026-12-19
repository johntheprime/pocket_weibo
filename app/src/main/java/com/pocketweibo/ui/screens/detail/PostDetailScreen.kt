package com.pocketweibo.ui.screens.detail

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.pocketweibo.data.media.VoiceRecordingController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.data.export.PostExport
import com.pocketweibo.data.export.PostExportComment
import com.pocketweibo.data.export.PostExportData
import com.pocketweibo.data.export.PostExportFormat
import com.pocketweibo.data.export.PostExportOptions
import com.pocketweibo.data.export.PostExportPreview
import com.pocketweibo.data.export.PostExportPreviewState
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.local.entity.PostReminderEntity
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.nextShakeReminderFireAtMillis
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.CommentVoiceComposerBar
import com.pocketweibo.ui.components.ExportSettingsUi
import com.pocketweibo.ui.components.PostAudioPlayerBar
import com.pocketweibo.ui.components.PostImageFullscreenViewer
import com.pocketweibo.ui.components.PostImageGallery
import com.pocketweibo.ui.components.RelativeTimeText
import com.pocketweibo.ui.components.SelectablePostBody
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.copyPlainToClipboard
import com.pocketweibo.ui.util.postOrCommentBodyForDisplay
import com.pocketweibo.ui.util.findActivity
import com.pocketweibo.ui.util.formatReminderFireToastTime
import com.pocketweibo.ui.util.formatReminderFireAt
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.util.reminderRepeatShortLabel
import com.pocketweibo.reminder.ReminderRepeatRule
import com.pocketweibo.ui.reminder.ReminderPickerDialog
import com.pocketweibo.ui.reminder.isReminderFireTimeValid
import com.pocketweibo.ui.theme.Background
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.TodoDone
import com.pocketweibo.ui.theme.TodoPending
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.theme.postTextSize
import com.pocketweibo.ui.util.formatExactTime
import com.pocketweibo.ui.util.formatExportCommentTime
import com.pocketweibo.ui.util.formatExportPostTime
import com.pocketweibo.ui.util.isTodoMarked
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PendingReminderSchedule(
    val fireAt: Long,
    val rule: String,
    val toastTextOverride: String?,
)

private const val COMMENT_VOICE_MAX_RECORD_MS = 120_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    postId: Long,
    onBack: () -> Unit,
    onTopicClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // ... (Keep your ViewModel and State logic the same)
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val viewModel: PostDetailViewModel = viewModel(factory = PostDetailViewModel.Factory(app.repository))
    val scope = rememberCoroutineScope()

    var pendingSchedule by remember { mutableStateOf<PendingReminderSchedule?>(null) }
    val voiceRecorder = remember { VoiceRecordingController(context.applicationContext) }
    var preparedVoiceFile by remember { mutableStateOf<File?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.release()
            preparedVoiceFile?.delete()
        }
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecorder.startRecordingOnNextMainFrame { ok ->
                if (ok) {
                    isRecordingVoice = true
                }
            }
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.toast_record_audio_denied),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val notifyPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingSchedule
        pendingSchedule = null
        if (granted && pending != null) {
            viewModel.scheduleReminderAt(pending.fireAt, pending.rule)
            val toastText = pending.toastTextOverride
                ?: context.getString(R.string.reminder_scheduled_toast)
            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
        } else if (!granted && pending != null) {
            Toast.makeText(
                context,
                context.getString(R.string.reminder_permission_denied_toast),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val scheduleReminderAt: (Long, String, String?) -> Unit = { fireAt, repeatRule, toastTextOverride ->
        if (!isReminderFireTimeValid(fireAt, System.currentTimeMillis())) {
            Toast.makeText(
                context,
                context.getString(R.string.post_detail_remind_time_past),
                Toast.LENGTH_SHORT
            ).show()
        } else if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingSchedule = PendingReminderSchedule(fireAt, repeatRule, toastTextOverride)
            notifyPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.scheduleReminderAt(fireAt, repeatRule)
            val toastText = toastTextOverride
                ?: context.getString(R.string.reminder_scheduled_toast)
            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
        }
    }

    val openExactAlarmSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
    val openAppDetailsSettings: () -> Unit = {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    var detailOpenedAt by remember(postId) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(postId) {
        viewModel.loadPost(postId)
        detailOpenedAt = SystemClock.elapsedRealtime()
    }

    val post by viewModel.post.collectAsStateWithLifecycle()
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    // F-069: hidden comments fold to the bottom of the list until the user restores them.
    val visibleComments = comments.filter { it.hiddenAt == 0L }
    val hiddenComments = comments.filter { it.hiddenAt != 0L }
    var hiddenCommentsExpanded by remember(postId) { mutableStateOf(false) }
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val todoLastFiredAt by viewModel.todoLastFiredAt.collectAsStateWithLifecycle()
    var commentText by remember { mutableStateOf("") }
    var lastCommentEditedAt by remember(postId) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var lastShakeReminderScheduledAt by remember(postId) { mutableLongStateOf(0L) }
    var imageViewer by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    val detailListState = rememberLazyListState()
    var scrollToNewestCommentAfterSend by remember { mutableStateOf(false) }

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

    LaunchedEffect(comments.size, comments.firstOrNull()?.id) {
        if (scrollToNewestCommentAfterSend && comments.isNotEmpty()) {
            scrollToNewestCommentAfterSend = false
            delay(48)
            val newestCommentIndex = 2
            if (detailListState.layoutInfo.totalItemsCount > newestCommentIndex) {
                runCatching { detailListState.scrollToItem(newestCommentIndex) }
            }
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (!isRecordingVoice) return@LaunchedEffect
        delay(COMMENT_VOICE_MAX_RECORD_MS)
        if (!voiceRecorder.isActive) return@LaunchedEffect
        val file = voiceRecorder.stopRecording(finishedByMaxDuration = true) { }
        isRecordingVoice = false
        Toast.makeText(
            context,
            context.getString(R.string.toast_compose_voice_max_duration),
            Toast.LENGTH_SHORT
        ).show()
        if (file != null) {
            preparedVoiceFile = file
        }
    }

    PostDetailShakeToReminderEffect(
        canSchedule = post != null,
        lastCommentEditedAtMark = lastCommentEditedAt,
        detailOpenedAtMark = detailOpenedAt,
        lastShakeReminderScheduledAtMark = lastShakeReminderScheduledAt,
        onShakeReminder = {
            scope.launch {
                val settings = withContext(Dispatchers.IO) {
                    UiPreferences.getShakeReminderSettings(app)
                }
                val fireAt = nextShakeReminderFireAtMillis(settings)
                if (!isReminderFireTimeValid(fireAt, System.currentTimeMillis())) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.post_detail_remind_time_past),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }
                lastShakeReminderScheduledAt = SystemClock.elapsedRealtime()
                val whenText = context.resources.formatReminderFireToastTime(fireAt)
                val shakeToast = context.getString(R.string.toast_shake_reminder_set_fmt, whenText)
                scheduleReminderAt(fireAt, ReminderRepeatRule.NONE, shakeToast)
            }
        }
    )

    Box(modifier = modifier.fillMaxSize()) {
    // Use Scaffold: It is specifically designed to handle top bars and bottom bars
    // while managing inner content padding correctly.
    androidx.compose.material3.Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column {
                WeiboTitleBar(
                    title = stringResource(R.string.title_post_detail),
                    leftIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.Default.ArrowBack,
                                stringResource(R.string.back_cd),
                                tint = WeiboOrange
                            )
                        }
                    }
                )
                Divider(thickness = 0.5.dp)
            }
        },
        bottomBar = {
            // Pinning this to the bottomBar slot of the Scaffold handles the keyboard transition best.
            // A single inset owner: max(IME, navigation bar) keeps the composer directly on top of
            // the keyboard instead of stacking both paddings into a blank strip.
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
                    )
                ) {
                    Divider(thickness = 0.5.dp)
                    val canSendComment = commentText.isNotBlank() || preparedVoiceFile != null
                    CommentVoiceComposerBar(
                        text = commentText,
                        onTextChange = {
                            commentText = it
                            lastCommentEditedAt = SystemClock.elapsedRealtime()
                        },
                        commentHint = stringResource(R.string.post_detail_comment_hint),
                        preparedVoice = preparedVoiceFile != null,
                        voiceReadyLabel = stringResource(R.string.compose_voice_ready),
                        onClearVoiceDraft = {
                            preparedVoiceFile?.delete()
                            preparedVoiceFile = null
                        },
                        isRecording = isRecordingVoice,
                        onMicClick = {
                            if (isRecordingVoice) {
                                val file = voiceRecorder.stopRecording(finishedByMaxDuration = false) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.toast_compose_voice_too_short),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                isRecordingVoice = false
                                if (file != null) preparedVoiceFile = file
                            } else {
                                when {
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) != PackageManager.PERMISSION_GRANTED -> {
                                        recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                    else -> {
                                        voiceRecorder.startRecordingOnNextMainFrame { ok ->
                                            if (ok) {
                                                isRecordingVoice = true
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        micContentDescription = stringResource(R.string.compose_voice_cd),
                        sendContentDescription = stringResource(R.string.post_detail_send_cd),
                        sendEnabled = canSendComment,
                        onSend = {
                            if (!canSendComment) return@CommentVoiceComposerBar
                            scrollToNewestCommentAfterSend = true
                            viewModel.addComment(commentText, preparedVoiceFile)
                            commentText = ""
                            preparedVoiceFile = null
                        },
                        onRecordingBannerTap = {
                            if (isRecordingVoice) {
                                val file = voiceRecorder.stopRecording(finishedByMaxDuration = false) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.toast_compose_voice_too_short),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                isRecordingVoice = false
                                if (file != null) {
                                    preparedVoiceFile = file
                                    scrollToNewestCommentAfterSend = true
                                    viewModel.addComment(commentText, preparedVoiceFile)
                                    commentText = ""
                                    preparedVoiceFile = null
                                }
                            }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
        }
    ) { innerPadding ->
        // The innerPadding automatically accounts for the topBar and the bottomBar (including keyboard)
        LazyColumn(
            state = detailListState,
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                // The bottom bar already reserves the IME/navigation-bar space via innerPadding;
                // adding imePadding() here doubled it and left a keyboard-height gap above the input.
                .padding(innerPadding)
        ) {
            post?.let { currentPost ->
                item {
                    Column {
                        PostDetailCard(
                            post = currentPost,
                            onTopicClick = onTopicClick,
                            onShareClick = {
                                sharePost(
                                    context,
                                    context.identityDisplayName(currentPost.identityName),
                                    currentPost.content
                                )
                            },
                            onPostImageClick = { index ->
                                imageViewer = PostAttachmentStorage.parseStoredPaths(currentPost.imageUris) to index
                            },
                            onCopyPost = {
                                context.copyPlainToClipboard(
                                    context.getString(R.string.post_detail_copy_label),
                                    currentPost.content,
                                    toast = context.getString(R.string.toast_clipboard_copied)
                                )
                            },
                            onExportPdf = { startExportPreview(PostExportFormat.PDF) },
                            onExportPng = { startExportPreview(PostExportFormat.PNG) },
                            onPrint = { printPostAsPdf() },
                            onDeletePost = { viewModel.deletePost(onBack) },
                            onTogglePin = { viewModel.togglePin() },
                            todoLastFiredAt = todoLastFiredAt,
                            onToggleTodoDone = {
                                viewModel.setTodoDone(currentPost.todoDoneAt == null)
                            },
                            onScheduleReminderAt = scheduleReminderAt,
                            onOpenExactAlarmSettings = openExactAlarmSettings,
                            onOpenAppDetailsSettings = openAppDetailsSettings
                        )
                        if (reminders.isNotEmpty()) {
                            ReminderDetailsSection(reminders = reminders)
                        }
                    }
                }

                item { CommentsHeader(commentCount = comments.size, comments = comments) }

                if (comments.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                stringResource(R.string.comments_empty),
                                fontSize = 14.sp,
                                color = GrayMiddle
                            )
                        }
                    }
                } else {
                    items(visibleComments, key = { it.id }) { comment ->
                        CommentCard(
                            comment = comment,
                            onHideClick = {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.toast_comment_hidden),
                                    Toast.LENGTH_SHORT
                                ).show()
                                viewModel.setCommentHidden(comment.id, true)
                            }
                        )
                        Divider(thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    if (hiddenComments.isNotEmpty()) {
                        item(key = "hidden_comments_fold") {
                            HiddenCommentsFold(
                                hiddenComments = hiddenComments,
                                expanded = hiddenCommentsExpanded,
                                onToggleExpanded = { hiddenCommentsExpanded = !hiddenCommentsExpanded },
                                onRestore = { commentId ->
                                    viewModel.setCommentHidden(commentId, false)
                                }
                            )
                            Divider(thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }

        imageViewer?.let { (paths, start) ->
            PostImageFullscreenViewer(
                paths = paths,
                initialIndex = start,
                onDismiss = { imageViewer = null }
            )
        }

        PostExportPreviewDialog(
            state = exportPreviewState,
            settings = exportSettings,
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
            onDismiss = {
                exportFormat = null
                exportPreviewState = null
                exportRefreshing = false
            },
            onShare = { format, bytes -> sharePreview(format, bytes) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostDetailCard(
    post: com.pocketweibo.data.local.dao.PostWithIdentity,
    onTopicClick: (String) -> Unit,
    onShareClick: () -> Unit,
    onPostImageClick: (Int) -> Unit,
    onCopyPost: () -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    onPrint: () -> Unit,
    onDeletePost: () -> Unit,
    onTogglePin: () -> Unit,
    todoLastFiredAt: Long?,
    onToggleTodoDone: () -> Unit,
    onScheduleReminderAt: (Long, String, String?) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenAppDetailsSettings: () -> Unit
) {
    val shareLabel = stringResource(R.string.post_detail_action_share)
    val remindLabel = stringResource(R.string.post_detail_action_remind)
    val commentCd = stringResource(R.string.post_detail_comment_cd)
    val moreCd = stringResource(R.string.post_detail_more_cd)
    val shareCd = stringResource(R.string.post_detail_share_cd)
    val displayName = identityDisplayName(post.identityName)
    var moreExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRemindPicker by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top
            ) {
                Avatar(
                    name = displayName,
                    color = Color(0xFF4A90D9),
                    size = 56.dp,
                    avatarResName = post.identityAvatarResName,
                    customAvatarUri = post.identityCustomAvatarUri
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = displayName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = GrayDark
                    )
                    RelativeTimeText(
                        timestamp = post.createdAt,
                        preset = RelativeTimePreset.PostDetail,
                        fontSize = 13.sp,
                        color = GrayMiddle,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Box {
                    IconButton(onClick = { moreExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = moreCd,
                            tint = GrayMiddle
                        )
                    }
                    DropdownMenu(
                        expanded = moreExpanded,
                        onDismissRequest = { moreExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.post_detail_menu_copy)) },
                            onClick = {
                                moreExpanded = false
                                onCopyPost()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.post_detail_menu_share)) },
                            onClick = {
                                moreExpanded = false
                                onShareClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.post_detail_menu_export_pdf)) },
                            onClick = {
                                moreExpanded = false
                                onExportPdf()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.post_detail_menu_export_png)) },
                            onClick = {
                                moreExpanded = false
                                onExportPng()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.post_detail_menu_print)) },
                            onClick = {
                                moreExpanded = false
                                onPrint()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (post.isPinned) stringResource(R.string.post_detail_menu_unpin)
                                    else stringResource(R.string.post_detail_menu_pin)
                                )
                            },
                            onClick = {
                                moreExpanded = false
                                onTogglePin()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.post_detail_menu_delete)) },
                            onClick = {
                                moreExpanded = false
                                showDeleteConfirm = true
                            }
                        )
                    }
                }
            }

            val todoRelevant = post.todoDoneAt != null ||
                isTodoMarked(post.content) ||
                todoLastFiredAt != null
            if (todoRelevant) {
                PostTodoStatus(
                    doneAt = post.todoDoneAt,
                    lastFiredAt = todoLastFiredAt,
                    onToggleDone = onToggleTodoDone,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            SelectablePostBody(
                text = post.content,
                onTopicClick = onTopicClick,
                style = TextStyle(
                    fontSize = 16.sp,
                    color = GrayDark,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Normal
                ),
                modifier = Modifier.padding(top = 12.dp)
            )

            if (PostAttachmentStorage.parseStoredPaths(post.imageUris).isNotEmpty()) {
                PostImageGallery(
                    imageUris = post.imageUris,
                    maxHeight = 160.dp,
                    modifier = Modifier.padding(top = 12.dp),
                    enableImageClick = true,
                    onImageClick = onPostImageClick,
                    imageContentDescription = stringResource(R.string.post_image_detail_cd)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                ActionButton(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = shareCd,
                            tint = GrayMiddle,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = shareLabel,
                    onClick = onShareClick
                )
                Spacer(modifier = Modifier.width(24.dp))
                ActionButton(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = remindLabel,
                            tint = GrayMiddle,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = remindLabel,
                    onClick = { showRemindPicker = true }
                )
                Spacer(modifier = Modifier.width(24.dp))
                ActionButton(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = commentCd,
                            tint = GrayMiddle,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = "${post.commentCount}",
                    onClick = { }
                )
            }

            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text(stringResource(R.string.post_detail_delete_confirm_title)) },
                    text = { Text(stringResource(R.string.post_detail_delete_confirm_body)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteConfirm = false
                                onDeletePost()
                            }
                        ) {
                            Text(stringResource(R.string.delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                )
            }
            if (showRemindPicker) {
                ReminderPickerDialog(
                    onDismissRequest = { showRemindPicker = false },
                    onScheduleAt = { fireAt, repeatRule ->
                        showRemindPicker = false
                        onScheduleReminderAt(fireAt, repeatRule, null)
                    },
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onOpenAppDetailsSettings = onOpenAppDetailsSettings,
                    titleText = stringResource(R.string.post_detail_remind_title),
                    additionalHint = null
                )
            }
        }
    }
}

/** TODO status is part of the post itself, so it is visible from detail and can be toggled there. */
@Composable
private fun PostTodoStatus(
    doneAt: Long?,
    lastFiredAt: Long?,
    onToggleDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    val done = doneAt != null
    val accent = if (done) TodoDone else TodoPending
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (done) Icons.Default.Check else Icons.Default.Schedule,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            ) {
                Text(
                    text = stringResource(
                        if (done) R.string.post_detail_todo_done_title
                        else R.string.post_detail_todo_pending_title
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                if (doneAt != null) {
                    Text(
                        text = stringResource(
                            R.string.post_detail_todo_done_at,
                            resources.formatExactTime(doneAt)
                        ),
                        fontSize = 11.sp,
                        color = GrayMiddle,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                } else if (lastFiredAt != null) {
                    Text(
                        text = stringResource(
                            R.string.post_detail_todo_reminder_fired,
                            resources.formatExactTime(lastFiredAt)
                        ),
                        fontSize = 11.sp,
                        color = GrayMiddle,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            TextButton(onClick = onToggleDone) {
                Text(
                    text = stringResource(
                        if (done) R.string.post_detail_todo_reopen
                        else R.string.post_detail_todo_mark_done
                    ),
                    fontSize = 12.sp,
                    color = accent
                )
            }
        }
    }
}

/** Pending reminders for the open post; hidden entirely when the post has none. */
@Composable
private fun ReminderDetailsSection(reminders: List<PostReminderEntity>) {
    val res = LocalContext.current.resources
    Divider(thickness = 0.5.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = WeiboOrange,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.post_detail_reminder_section_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = GrayDark,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .weight(1f)
                )
                Text(
                    text = "(${reminders.size})",
                    fontSize = 14.sp,
                    color = GrayMiddle
                )
            }
            reminders.forEach { reminder ->
                val fireText = res.formatReminderFireAt(reminder.fireAtMillis)
                val repeatText = res.reminderRepeatShortLabel(reminder.repeatRule)
                Text(
                    text = if (repeatText != null) {
                        stringResource(R.string.post_detail_reminder_row_repeat, fireText, repeatText)
                    } else {
                        stringResource(R.string.post_detail_reminder_row_once, fireText)
                    },
                    fontSize = 13.sp,
                    color = WeiboOrange,
                    modifier = Modifier.padding(top = 6.dp, start = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun ActionButton(
    icon: @Composable () -> Unit,
    text: String,
    onClick: () -> Unit,
    tint: Color = GrayMiddle
) {
    Row(
        modifier = Modifier.clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Text(
            text = text,
            fontSize = 13.sp,
            color = tint,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Composable
private fun CommentsHeader(
    commentCount: Int,
    comments: List<CommentWithIdentity>
) {
    val context = LocalContext.current
    val voiceOnlyLabel = stringResource(R.string.comment_body_voice_only)
    val header = stringResource(R.string.comments_header)
    val copyAllCd = stringResource(R.string.comments_copy_all_cd)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = header,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = GrayDark
                )
                if (commentCount > 0) {
                    Text(
                        text = " ($commentCount)",
                        fontSize = 15.sp,
                        color = GrayMiddle
                    )
                }
            }
            if (commentCount > 0) {
                TextButton(
                    onClick = {
                        val text = comments
                            .sortedBy { it.createdAt }
                            .mapIndexed { index, c ->
                                val line = postOrCommentBodyForDisplay(c.content, c.audioPath, voiceOnlyLabel).trim()
                                "${index + 1}. $line"
                            }
                            .joinToString(separator = "\n\n")
                        context.copyPlainToClipboard(
                            label = context.getString(R.string.clipboard_label_all_comments),
                            text = text,
                            toast = context.getString(R.string.toast_all_comments_copied)
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.semantics { contentDescription = copyAllCd }
                ) {
                    Text(
                        text = stringResource(R.string.comments_copy_all),
                        color = WeiboOrange,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CommentCard(
    comment: CommentWithIdentity,
    onHideClick: (() -> Unit)? = null,
    onRestoreClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipLabel = stringResource(R.string.clipboard_label_comment)
    val copiedToast = stringResource(R.string.toast_comment_copied)
    val copyActionLabel = stringResource(R.string.comment_action_copy)
    val hideActionLabel = stringResource(R.string.comment_action_hide)
    val displayName = identityDisplayName(comment.identityName)
    val voiceOnlyLabel = stringResource(R.string.comment_body_voice_only)
    val bodyDisplay = postOrCommentBodyForDisplay(comment.content, comment.audioPath, voiceOnlyLabel)
    var showActionsSheet by remember { mutableStateOf(false) }
    val copyComment: () -> Unit = {
        context.copyPlainToClipboard(clipLabel, bodyDisplay, toast = copiedToast)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    // F-069: long press opens the action sheet (copy / hide) instead of copying directly.
                    if (onHideClick != null) showActionsSheet = true else copyComment()
                }
            ),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .alpha(if (onRestoreClick != null) 0.6f else 1f)
        ) {
            Row(
                verticalAlignment = Alignment.Top
            ) {
                Avatar(
                    name = displayName,
                    color = Color(0xFF4A90D9),
                    size = 40.dp,
                    avatarResName = comment.identityAvatarResName,
                    customAvatarUri = comment.identityCustomAvatarUri
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = GrayDark
                        )
                        Text(
                            text = " · ",
                            fontSize = 12.sp,
                            color = GrayMiddle
                        )
                        RelativeTimeText(
                            timestamp = comment.createdAt,
                            preset = RelativeTimePreset.PostDetail,
                            fontSize = 12.sp,
                            color = GrayMiddle
                        )
                    }
                    Text(
                        text = bodyDisplay,
                        fontSize = postTextSize(14.sp),
                        color = GrayDark,
                        lineHeight = postTextSize(20.sp),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    if (comment.audioPath.isNotBlank()) {
                        PostAudioPlayerBar(
                            relativeAudioPath = comment.audioPath,
                            modifier = Modifier.padding(top = 8.dp),
                            compact = true,
                        )
                    }
                    if (onRestoreClick != null) {
                        TextButton(
                            onClick = onRestoreClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.comment_unhide),
                                color = WeiboOrange,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
    if (onHideClick != null && showActionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showActionsSheet = false }
        ) {
            CommentActionRow(
                icon = {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = GrayDark,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = copyActionLabel,
                onClick = {
                    showActionsSheet = false
                    copyComment()
                }
            )
            CommentActionRow(
                icon = {
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = GrayDark,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = hideActionLabel,
                onClick = {
                    showActionsSheet = false
                    onHideClick()
                }
            )
        }
    }
}

/** One full-width row in the comment long-press action sheet (F-069). */
@Composable
private fun CommentActionRow(
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Text(
            text = label,
            fontSize = 16.sp,
            color = GrayDark,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

/**
 * F-069: collapsed bar at the bottom of the comment list counting hidden comments.
 * Tapping expands the hidden comments inline; each offers a restore action.
 */
@Composable
private fun HiddenCommentsFold(
    hiddenComments: List<CommentWithIdentity>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRestore: (Long) -> Unit
) {
    Column {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = null,
                    tint = GrayMiddle,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (expanded) {
                        stringResource(R.string.comments_hidden_expanded, hiddenComments.size)
                    } else {
                        stringResource(R.string.comments_hidden_collapsed, hiddenComments.size)
                    },
                    fontSize = 13.sp,
                    color = GrayMiddle,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        if (expanded) {
            hiddenComments.forEach { comment ->
                Divider(thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))
                CommentCard(
                    comment = comment,
                    onRestoreClick = { onRestore(comment.id) }
                )
            }
        }
    }
}

private fun sharePost(context: Context, authorName: String, content: String) {
    val shareText = "$authorName: $content"
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareText)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, context.getString(R.string.share_chooser_title))
    try {
        context.startActivity(shareIntent)
    } catch (e: Exception) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(context.getString(R.string.share_clip_label), shareText)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, context.getString(R.string.toast_clipboard_copied), Toast.LENGTH_SHORT).show()
    }
}
