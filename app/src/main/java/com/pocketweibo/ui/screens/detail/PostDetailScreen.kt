package com.pocketweibo.ui.screens.detail

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pocketweibo.data.media.VoiceRecordingController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.data.export.PostExportFormat
import com.pocketweibo.data.prefs.CommentCtaStyle
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.nextShakeReminderFireAtMillis
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.ui.components.PostImageFullscreenViewer
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.util.copyPlainToClipboard
import com.pocketweibo.ui.util.formatPostAndCommentsForCopy
import com.pocketweibo.ui.util.formatReminderFireToastTime
import com.pocketweibo.ui.util.postOrCommentBodyForDisplay
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.reminder.ReminderRepeatRule
import com.pocketweibo.ui.reminder.isReminderFireTimeValid
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.WeiboOrange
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
    onOpenPendingReminders: (Long?) -> Unit = {},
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

    val cachedPost by viewModel.post.collectAsStateWithLifecycle()
    // Drop any rows cached for a previously opened post on the first frame after switching,
    // before LaunchedEffect(postId) has had a chance to call loadPost(postId).
    val post = cachedPost?.takeIf { it.id == postId }
    // F-122: null = comments not loaded for this post yet; never render the empty state for it.
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val loadedComments = commentsForRequestedPost(postId, commentsState)
    val comments = loadedComments.orEmpty()
    // F-069: hidden comments fold to the bottom of the list until the user restores them.
    val visibleComments = comments.filter { it.hiddenAt == 0L }
    val hiddenComments = comments.filter { it.hiddenAt != 0L }
    var hiddenCommentsExpanded by remember(postId) { mutableStateOf(false) }
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val todoLastFiredAt by viewModel.todoLastFiredAt.collectAsStateWithLifecycle()
    var commentText by remember { mutableStateOf("") }
    /** Flat reply target: any comment (including a reply) can be replied to without nesting. */
    var replyTargetId by rememberSaveable(postId) { mutableStateOf<Long?>(null) }
    var replyTargetName by rememberSaveable(postId) { mutableStateOf<String?>(null) }
    val clearReplyTarget: () -> Unit = {
        replyTargetId = null
        replyTargetName = null
    }
    LaunchedEffect(loadedComments, replyTargetId) {
        val targetId = replyTargetId
        if (targetId != null && loadedComments?.none { it.id == targetId } == true) {
            clearReplyTarget()
        }
    }
    /** With no comments the docked composer stays hidden until the empty-state CTA asks for it. */
    var composerRequested by rememberSaveable(postId) { mutableStateOf(false) }
    var composerFocusSignal by remember(postId) { mutableIntStateOf(0) }
    val hideCommentCta = PocketTheme.style.postDetail.commentCtaStyle == CommentCtaStyle.HIDDEN
    val showCommentComposer = loadedComments?.isNotEmpty() == true ||
        composerRequested || hideCommentCta
    var lastCommentEditedAt by remember(postId) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var lastShakeReminderScheduledAt by remember(postId) { mutableLongStateOf(0L) }
    var imageViewer by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    val detailListState = rememberLazyListState()
    var scrollToNewestCommentAfterSend by remember { mutableStateOf(false) }

    val exportController = rememberPostDetailExportController(
        context = context,
        app = app,
        post = post,
        visibleComments = visibleComments
    )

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
            // Hidden while a post has no comments so the empty state can invite the first one;
            // once comments exist (or the CTA is tapped) the composer stays docked above the IME.
            if (showCommentComposer) {
                PostDetailComposerBar(
                    commentText = commentText,
                    onCommentTextChange = {
                        commentText = it
                        lastCommentEditedAt = SystemClock.elapsedRealtime()
                    },
                    preparedVoiceFile = preparedVoiceFile,
                    isRecordingVoice = isRecordingVoice,
                    onClearVoiceDraft = {
                        preparedVoiceFile?.delete()
                        preparedVoiceFile = null
                    },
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
                    onCancelRecording = {
                        voiceRecorder.cancelRecording()
                        isRecordingVoice = false
                    },
                    onSend = {
                        if (commentText.isNotBlank() || preparedVoiceFile != null) {
                            scrollToNewestCommentAfterSend = true
                            viewModel.addComment(commentText, preparedVoiceFile, replyTargetId)
                            clearReplyTarget()
                            commentText = ""
                            preparedVoiceFile = null
                        }
                    },
                    requestFocusSignal = composerFocusSignal,
                    replyTargetName = replyTargetName,
                    onCancelReply = clearReplyTarget
                )
            }
        }
    ) { innerPadding ->
        PostDetailBodyList(
            post = post,
            reminders = reminders,
            todoLastFiredAt = todoLastFiredAt,
            comments = loadedComments,
            visibleComments = visibleComments,
            hiddenComments = hiddenComments,
            hiddenCommentsExpanded = hiddenCommentsExpanded,
            detailListState = detailListState,
            contentPadding = innerPadding,
            onTopicClick = onTopicClick,
            onShareClick = { currentPost ->
                sharePost(
                    context,
                    context.identityDisplayName(currentPost.identityName),
                    currentPost.content
                )
            },
            onImageClick = { index, currentPost ->
                imageViewer = PostAttachmentStorage.parseStoredPaths(currentPost.imageUris) to index
            },
            onCopyPost = { currentPost ->
                context.copyPlainToClipboard(
                    context.getString(R.string.post_detail_copy_label),
                    currentPost.content,
                    toast = context.getString(R.string.toast_clipboard_copied)
                )
            },
            onCopyAllComments = {
                val voiceOnlyLabel = context.getString(R.string.comment_body_voice_only)
                val commentLines = visibleComments
                    .sortedBy { it.createdAt }
                    .map { c -> postOrCommentBodyForDisplay(c.content, c.audioPath, voiceOnlyLabel) }
                context.copyPlainToClipboard(
                    label = context.getString(R.string.clipboard_label_post_and_comments),
                    text = formatPostAndCommentsForCopy(post?.content.orEmpty(), commentLines),
                    toast = context.getString(R.string.toast_post_and_comments_copied)
                )
            },
            onExportPdf = { exportController.startExportPreview(PostExportFormat.PDF) },
            onExportPng = { exportController.startExportPreview(PostExportFormat.PNG) },
            onPrint = { exportController.printPostAsPdf() },
            onDeletePost = { viewModel.deletePost(onBack) },
            onTogglePin = { viewModel.togglePin() },
            onToggleTodoDone = { currentPost ->
                viewModel.setTodoDone(currentPost.todoDoneAt == null)
            },
            onScheduleReminderAt = scheduleReminderAt,
            onOpenExactAlarmSettings = openExactAlarmSettings,
            onOpenAppDetailsSettings = openAppDetailsSettings,
            onOpenPendingReminders = onOpenPendingReminders,
            onCancelReminder = { reminderId ->
                viewModel.cancelReminder(reminderId)
                Toast.makeText(
                    context,
                    context.getString(R.string.post_detail_reminder_cancelled),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onWriteFirstComment = {
                composerRequested = true
                composerFocusSignal += 1
            },
            onReplyComment = { comment ->
                replyTargetId = comment.id
                replyTargetName = context.identityDisplayName(comment.identityName)
                composerRequested = true
                composerFocusSignal += 1
            },
            onHideComment = { comment ->
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_comment_hidden),
                    Toast.LENGTH_SHORT
                ).show()
                viewModel.setCommentHidden(comment.id, true)
            },
            onToggleHiddenExpanded = { hiddenCommentsExpanded = !hiddenCommentsExpanded },
            onRestoreComment = { commentId ->
                viewModel.setCommentHidden(commentId, false)
            }
        )
    }

        imageViewer?.let { (paths, start) ->
            PostImageFullscreenViewer(
                paths = paths,
                initialIndex = start,
                onDismiss = { imageViewer = null }
            )
        }

        PostExportPreviewDialog(
            state = exportController.previewState,
            settings = exportController.settings,
            refreshing = exportController.refreshing,
            onHeaderAppNameChange = exportController.onHeaderAppNameChange,
            onFooterAppNameChange = exportController.onFooterAppNameChange,
            onShowAuthorChange = exportController.onShowAuthorChange,
            onTimeFormatChange = exportController.onTimeFormatChange,
            onPngResolutionChange = exportController.onPngResolutionChange,
            onDismiss = exportController.onDismissPreview,
            onShare = exportController.onShare,
        )
    }
}
