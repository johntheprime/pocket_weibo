package com.pocketweibo.ui.components

import android.media.MediaPlayer
import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.WeiboOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val RecordingAccent = Color(0xFFE5484D)

/** Elapsed timer shown while recording a voice comment, capped display as m:ss. */
internal fun formatCommentRecordingElapsed(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return String.format(Locale.US, "%d:%02d", safe / 60, safe % 60)
}

/**
 * Clean comment composer shared by post detail and the home comment sheet.
 *
 * - Idle: one rounded, auto-growing text field (1–6 lines) and a single voice button.
 * - Typing: the voice button stays available; the orange Send button appears.
 * - Recording: the whole bar becomes a focused recorder (cancel · pulse · timer · waveform · stop).
 * - Voice draft: a preview chip with play/pause and remove sits above the field; Send posts it.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CommentVoiceComposerBar(
    text: String,
    onTextChange: (String) -> Unit,
    commentHint: String,
    preparedVoiceFile: File?,
    voiceReadyLabel: String,
    onClearVoiceDraft: () -> Unit,
    isRecording: Boolean,
    onMicClick: () -> Unit,
    onCancelRecording: () -> Unit,
    micContentDescription: String,
    sendContentDescription: String,
    sendEnabled: Boolean,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    requestFocusSignal: Int = 0,
    textFieldShape: RoundedCornerShape = RoundedCornerShape(22.dp),
    textMaxLines: Int = 6,
    /** Display name of the comment being replied to; replies stay flat in the comment list. */
    replyTargetName: String? = null,
    onCancelReply: () -> Unit = {},
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val fieldFocused by interactionSource.collectIsFocusedAsState()
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    var elapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(isRecording) {
        if (!isRecording) {
            elapsedSeconds = 0
            return@LaunchedEffect
        }
        val startedAt = SystemClock.elapsedRealtime()
        while (true) {
            elapsedSeconds = ((SystemClock.elapsedRealtime() - startedAt) / 1000L).toInt()
            delay(200L)
        }
    }
    LaunchedEffect(isRecording) {
        if (isRecording) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }
    LaunchedEffect(requestFocusSignal) {
        if (requestFocusSignal > 0) {
            withFrameNanos { }
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Column(modifier = modifier) {
        if (replyTargetName != null) {
            ReplyTargetChip(targetName = replyTargetName, onCancel = onCancelReply)
            Spacer(modifier = Modifier.height(6.dp))
        }
        if (isRecording) {
            CommentRecordingPanel(
                elapsedSeconds = elapsedSeconds,
                onCancel = onCancelRecording,
                onStop = onMicClick,
            )
        } else {
            if (preparedVoiceFile != null) {
                VoiceDraftChip(
                    preparedFile = preparedVoiceFile,
                    readyLabel = voiceReadyLabel,
                    onRemove = onClearVoiceDraft,
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Row(verticalAlignment = Alignment.Bottom) {
                val fieldBorderColor = if (fieldFocused) WeiboOrange else primaryText.copy(alpha = 0.16f)
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    textStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = primaryText),
                    // Enter inserts a new paragraph; comments are sent with the Send button.
                    keyboardOptions = KeyboardOptions.Default,
                    interactionSource = interactionSource,
                    cursorBrush = SolidColor(WeiboOrange),
                    maxLines = textMaxLines,
                    minLines = 1,
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .border(1.dp, fieldBorderColor, textFieldShape)
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (text.isEmpty()) {
                                Text(
                                    text = commentHint,
                                    fontSize = 14.sp,
                                    color = secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                Spacer(modifier = Modifier.width(4.dp))

                val hasDraft = preparedVoiceFile != null
                val hasText = text.isNotBlank()
                if (!hasDraft && !hasText) {
                    IconButton(
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            onMicClick()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(WeiboOrange.copy(alpha = 0.12f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = micContentDescription,
                            tint = WeiboOrange,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                } else {
                    if (!hasDraft) {
                        IconButton(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onMicClick()
                            },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = micContentDescription,
                                tint = WeiboOrange,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onSend,
                        enabled = sendEnabled,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (sendEnabled) WeiboOrange
                                else primaryText.copy(alpha = 0.08f)
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = sendContentDescription,
                            tint = if (sendEnabled) Color.White else primaryText.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceDraftChip(
    preparedFile: File,
    readyLabel: String,
    onRemove: () -> Unit,
) {
    val playCd = stringResource(R.string.post_audio_play_cd)
    val pauseCd = stringResource(R.string.post_audio_pause_cd)
    val removeCd = stringResource(R.string.compose_voice_remove_cd)
    var playing by remember(preparedFile.absolutePath) { mutableStateOf(false) }
    val player by produceState<MediaPlayer?>(initialValue = null, preparedFile.absolutePath) {
        value = withContext(Dispatchers.IO) {
            val mp = MediaPlayer()
            try {
                mp.setDataSource(preparedFile.absolutePath)
                mp.prepare()
                mp
            } catch (_: Exception) {
                runCatching { mp.release() }
                null
            }
        }
    }
    DisposableEffect(player) {
        val p = player
        if (p != null) {
            p.setOnCompletionListener {
                playing = false
                runCatching { p.seekTo(0) }
            }
        }
        onDispose {
            if (p != null) {
                runCatching { p.stop() }
                runCatching { p.release() }
            }
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = WeiboOrange.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, WeiboOrange.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    val p = player ?: return@IconButton
                    if (playing) {
                        p.pause()
                        playing = false
                    } else {
                        p.start()
                        playing = true
                    }
                },
                enabled = player != null,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (playing) pauseCd else playCd,
                    tint = if (player != null) WeiboOrange else GrayMiddle,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = readyLabel,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = removeCd,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun CommentRecordingPanel(
    elapsedSeconds: Int,
    onCancel: () -> Unit,
    onStop: () -> Unit,
) {
    val cancelCd = stringResource(R.string.comment_voice_cancel_cd)
    val stopCd = stringResource(R.string.comment_voice_stop_cd)
    val elapsedText = formatCommentRecordingElapsed(elapsedSeconds)
    val elapsedCd = stringResource(R.string.comment_voice_recording_time, elapsedText)
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = RecordingAccent.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, RecordingAccent.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onCancel,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = cancelCd,
                    tint = secondaryText,
                    modifier = Modifier.size(20.dp),
                )
            }
            RecordingPulseDot()
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = elapsedText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
                maxLines = 1,
                modifier = Modifier
                    .width(42.dp)
                    .semantics { contentDescription = elapsedCd },
            )
            Spacer(modifier = Modifier.width(4.dp))
            RecordingWaveform(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onStop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(WeiboOrange),
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = stopCd,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun RecordingPulseDot() {
    val transition = rememberInfiniteTransition(label = "comment_rec_dot")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dotAlpha",
    )
    Box(
        modifier = Modifier
            .size(9.dp)
            .background(RecordingAccent.copy(alpha = alpha), CircleShape),
    )
}

@Composable
private fun RecordingWaveform(modifier: Modifier = Modifier) {
    val barHeights = listOf(6, 12, 18, 10, 16, 20, 9, 15, 7)
    Row(
        modifier = modifier.height(22.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        barHeights.forEachIndexed { index, baseHeight ->
            val transition = rememberInfiniteTransition(label = "comment_rec_wave_$index")
            val scale by transition.animateFloat(
                initialValue = 0.32f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 420 + (index % 3) * 90,
                        delayMillis = (index * 70) % 280,
                        easing = LinearEasing,
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "barScale",
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .width(3.dp)
                    .height((baseHeight * scale).dp.coerceAtLeast(3.dp))
                    .clip(RoundedCornerShape(50))
                    .background(RecordingAccent.copy(alpha = 0.85f)),
            )
        }
    }
}
