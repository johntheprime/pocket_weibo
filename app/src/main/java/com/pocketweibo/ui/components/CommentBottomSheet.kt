package com.pocketweibo.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.media.VoiceRecordingController
import com.pocketweibo.ui.util.identityDisplayName
import kotlinx.coroutines.delay
import java.io.File

private const val COMMENT_DELETE_WINDOW_MS = 48L * 60L * 60L * 1000L
private const val COMMENT_VOICE_MAX_RECORD_MS = 120_000L

/**
 * The panel takes exactly this fraction of the screen, so the post being commented on always has
 * room above it (the feed scrolls that post to the top before opening) instead of the old 92%
 * sheet that covered the feed. While the keyboard is open the cap is relaxed so the composer and
 * comment list still fit above the IME.
 */
internal const val COMMENT_SHEET_MAX_HEIGHT_FRACTION = 0.5f
private const val COMMENT_SHEET_IME_MAX_HEIGHT_FRACTION = 0.92f

internal fun commentSheetHeightFraction(imeVisible: Boolean): Float =
    if (imeVisible) COMMENT_SHEET_IME_MAX_HEIGHT_FRACTION else COMMENT_SHEET_MAX_HEIGHT_FRACTION

/** Hides the header's jump-to-post action while the IME covers the commented post. */
internal fun commentSheetJumpToPostAction(
    imeVisible: Boolean,
    onJumpToPost: (() -> Unit)?
): (() -> Unit)? = if (imeVisible) null else onJumpToPost

/** Uses device clock; same rule as UI copy in [CommentSheetItem]. */
fun isCommentWithinDeleteWindow(createdAt: Long): Boolean =
    System.currentTimeMillis() - createdAt <= COMMENT_DELETE_WINDOW_MS

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommentBottomSheet(
    sheetState: SheetState,
    /** `null` while the post's comments are still loading; empty list is a real empty state. */
    comments: List<CommentWithIdentity>?,
    activeIdentity: IdentityEntity?,
    onDismiss: () -> Unit,
    onSendComment: (String, File?, Long?) -> Unit,
    onDeleteComment: (Long) -> Unit,
    /** Optional action to bring the commented post to the top without dismissing the sheet. */
    onJumpToPost: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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

    var commentText by remember { mutableStateOf("") }
    /** Flat reply target; replies of any depth stay in this same comment list. */
    var replyTargetId by remember { mutableStateOf<Long?>(null) }
    var replyTargetName by remember { mutableStateOf<String?>(null) }
    val clearReplyTarget: () -> Unit = {
        replyTargetId = null
        replyTargetName = null
    }
    val replyCommentIds = remember(comments) { commentReplyIds(comments.orEmpty()) }
    val commentListState = rememberLazyListState()
    var scrollToNewestAfterSend by remember { mutableStateOf(false) }
    LaunchedEffect(comments, replyTargetId) {
        val targetId = replyTargetId
        if (targetId != null && comments?.none { it.id == targetId } == true) {
            clearReplyTarget()
        }
    }

    LaunchedEffect(comments?.size, comments?.firstOrNull()?.id) {
        if (scrollToNewestAfterSend && !comments.isNullOrEmpty()) {
            scrollToNewestAfterSend = false
            delay(48)
            runCatching { commentListState.scrollToItem(0) }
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

    val maxSheetHeight = LocalConfiguration.current.screenHeightDp.dp *
        commentSheetHeightFraction(WindowInsets.isImeVisible)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = commentSheetPanelColor(),
        modifier = modifier,
        // F-111: drop the tall default drag-handle forehead; the header sits snug at the top.
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
        ) {
            CommentSheetHeader(
                commentCount = comments?.size,
                onDismiss = onDismiss,
                onJumpToPost = commentSheetJumpToPostAction(
                    imeVisible = WindowInsets.isImeVisible,
                    onJumpToPost = onJumpToPost
                )
            )
            Divider(thickness = 0.5.dp, color = commentSheetHairlineColor())

            when {
                // Wait for the first Room emission before showing either the empty card or a
                // list, so opening a post with comments never blinks the empty state.
                comments == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
                comments.isEmpty() -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        item(key = "comments_empty") {
                            CommentSheetEmptyState()
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = commentListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            CommentSheetItem(
                                comment = comment,
                                replyCommentIds = replyCommentIds,
                                isOwnComment = activeIdentity != null && comment.identityId == activeIdentity.id,
                                canDeleteComment = isCommentWithinDeleteWindow(comment.createdAt),
                                onDelete = { onDeleteComment(comment.id) },
                                onReplyClick = {
                                    replyTargetId = comment.id
                                    replyTargetName = context.identityDisplayName(comment.identityName)
                                }
                            )
                        }
                    }
                }
            }

            val canSend = activeIdentity != null && (commentText.isNotBlank() || preparedVoiceFile != null)
            CommentSheetComposerDock(
                activeIdentity = activeIdentity,
                commentText = commentText,
                onCommentTextChange = { commentText = it },
                preparedVoiceFile = preparedVoiceFile,
                onClearVoiceDraft = {
                    preparedVoiceFile?.delete()
                    preparedVoiceFile = null
                },
                isRecording = isRecordingVoice,
                onCancelRecording = {
                    voiceRecorder.cancelRecording()
                    isRecordingVoice = false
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
                sendEnabled = canSend,
                onSend = {
                    if (!canSend) return@CommentSheetComposerDock
                    scrollToNewestAfterSend = true
                    onSendComment(commentText, preparedVoiceFile, replyTargetId)
                    clearReplyTarget()
                    commentText = ""
                    preparedVoiceFile = null
                },
                replyTargetName = replyTargetName,
                onCancelReply = clearReplyTarget
            )
        }
    }
}
