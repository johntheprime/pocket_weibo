package com.pocketweibo.ui.components

import android.media.MediaPlayer
import android.media.PlaybackParams
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.media.AUDIO_WAVEFORM_BAR_COUNT
import com.pocketweibo.data.media.AudioWaveformAnalyzer
import com.pocketweibo.data.media.CommentAttachmentStorage
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.data.media.formatAudioClock
import com.pocketweibo.data.media.shouldShowAudioWaveform
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.audioPlaybackSpeedLabel
import com.pocketweibo.ui.util.nextAudioPlaybackSpeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Applies speed while keeping the original pitch (pitch 1.0) so speech tone is preserved. */
private fun applyAudioPlaybackSpeed(player: MediaPlayer, speed: Float) {
    runCatching {
        player.playbackParams = PlaybackParams()
            .setSpeed(speed)
            .setPitch(1.0f)
    }
}

@Composable
fun PostAudioPlayerBar(
    relativeAudioPath: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val file = remember(relativeAudioPath) {
        if (relativeAudioPath.isBlank()) null
        else {
            val norm = relativeAudioPath.replace('\\', '/').trimStart('/')
            when {
                norm.startsWith("${CommentAttachmentStorage.REL_ROOT}/") ->
                    CommentAttachmentStorage.fileForRelativePath(context, norm).takeIf { it.isFile }
                else -> PostAttachmentStorage.fileForRelativePath(context, relativeAudioPath).takeIf { it.isFile }
            }
        }
    } ?: return

    var playing by remember(relativeAudioPath) { mutableStateOf(false) }
    var speed by remember(relativeAudioPath) { mutableStateOf(1f) }
    var positionMs by remember(relativeAudioPath) { mutableLongStateOf(0L) }

    // BUG-007: prepare off the main thread; release the player if setDataSource/prepare fails.
    val player by produceState<MediaPlayer?>(initialValue = null, relativeAudioPath) {
        value = withContext(Dispatchers.IO) {
            val mp = MediaPlayer()
            try {
                mp.setDataSource(file.absolutePath)
                mp.prepare()
                mp
            } catch (e: Exception) {
                runCatching { mp.release() }
                null
            }
        }?.apply {
            setOnCompletionListener {
                playing = false
                positionMs = 0L
                runCatching { seekTo(0) }
            }
        }
    }

    DisposableEffect(player) {
        val p = player
        onDispose {
            runCatching {
                p?.stop()
                p?.release()
            }
        }
    }

    val readyPlayer = player ?: return
    val durationMs = remember(readyPlayer) {
        runCatching { readyPlayer.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
    }
    val showWaveform = shouldShowAudioWaveform(durationMs)

    val waveform by produceState<List<Float>>(
        initialValue = emptyList(),
        file.absolutePath,
        showWaveform
    ) {
        value = if (showWaveform) {
            withContext(Dispatchers.IO) {
                AudioWaveformAnalyzer.analyze(file.absolutePath) ?: emptyList()
            }
        } else {
            emptyList()
        }
    }

    LaunchedEffect(readyPlayer, playing) {
        if (!playing) return@LaunchedEffect
        while (true) {
            positionMs = runCatching { readyPlayer.currentPosition.toLong() }
                .getOrDefault(positionMs)
                .coerceIn(0L, durationMs.coerceAtLeast(1L))
            delay(50L)
        }
    }

    val playCd = stringResource(R.string.post_audio_play_cd)
    val pauseCd = stringResource(R.string.post_audio_pause_cd)
    val badge = stringResource(R.string.post_audio_badge)

    val onPlayPause: () -> Unit = {
        if (playing) {
            positionMs = runCatching { readyPlayer.currentPosition.toLong() }
                .getOrDefault(positionMs)
            readyPlayer.pause()
            playing = false
        } else {
            applyAudioPlaybackSpeed(readyPlayer, speed)
            readyPlayer.start()
            playing = true
        }
    }
    val onCycleSpeed: () -> Unit = {
        val next = nextAudioPlaybackSpeed(speed)
        speed = next
        if (playing) applyAudioPlaybackSpeed(readyPlayer, next)
    }

    Row(
        modifier = modifier
            .background(WeiboOrange.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showWaveform) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp, end = 2.dp)
            ) {
                AudioWaveformSeekBar(
                    amplitudes = waveform,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = { target ->
                        val safe = target.coerceIn(0L, durationMs.coerceAtLeast(0L))
                        positionMs = safe
                        runCatching { readyPlayer.seekTo(safe.toInt()) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatAudioClock(positionMs),
                        fontSize = 10.5.sp,
                        color = GrayDark.copy(alpha = 0.72f)
                    )
                    Text(
                        text = formatAudioClock(durationMs),
                        fontSize = 10.5.sp,
                        color = GrayDark.copy(alpha = 0.72f)
                    )
                }
            }
        } else {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = null,
                tint = WeiboOrange,
                modifier = Modifier.padding(end = 4.dp),
            )
            Text(
                text = badge,
                fontSize = if (compact) 12.sp else 14.sp,
                color = GrayDark,
                modifier = Modifier.weight(1f),
            )
        }
        AudioSpeedChip(speed = speed, compact = compact, onCycle = onCycleSpeed)
        IconButton(onClick = onPlayPause) {
            Icon(
                imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (playing) pauseCd else playCd,
                tint = WeiboOrange,
            )
        }
    }
}

@Composable
private fun AudioWaveformSeekBar(
    amplitudes: List<Float>,
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val seekCd = stringResource(R.string.post_audio_seek_cd)
    val playedColor = WeiboOrange
    val unplayedColor = WeiboOrange.copy(alpha = 0.28f)
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    Canvas(
        modifier = modifier
            .height(28.dp)
            .semantics {
                contentDescription = seekCd
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            }
            .pointerInput(durationMs) {
                if (durationMs <= 0L) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    fun seekToX(x: Float) {
                        val width = size.width.toFloat()
                        if (width <= 0f) return
                        val fraction = (x / width).coerceIn(0f, 1f)
                        onSeek((fraction * durationMs).toLong())
                    }
                    seekToX(down.position.x)
                    drag(down.id) { change ->
                        seekToX(change.position.x)
                        change.consume()
                    }
                }
            }
    ) {
        val bars = if (amplitudes.isEmpty()) {
            List(AUDIO_WAVEFORM_BAR_COUNT) { 0.16f }
        } else {
            amplitudes
        }
        val gap = 2.dp.toPx()
        val barWidth = ((size.width - gap * (bars.size - 1)) / bars.size).coerceAtLeast(1f)
        val minHeight = 3.dp.toPx()
        bars.forEachIndexed { index, amplitude ->
            val x = index * (barWidth + gap)
            val height = (amplitude.coerceIn(0f, 1f) * size.height)
                .coerceIn(minHeight, size.height)
            val played = (index + 0.5f) / bars.size <= progress
            drawRoundRect(
                color = if (played) playedColor else unplayedColor,
                topLeft = Offset(x, (size.height - height) / 2f),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun AudioSpeedChip(
    speed: Float,
    compact: Boolean,
    onCycle: () -> Unit
) {
    val label = audioPlaybackSpeedLabel(speed)
    val speedCd = stringResource(R.string.post_audio_speed_cd, label)
    Box(
        modifier = Modifier
            .padding(end = 4.dp)
            .clip(RoundedCornerShape(50))
            .background(WeiboOrange.copy(alpha = 0.16f))
            .clickable(role = Role.Button, onClick = onCycle)
            .semantics { contentDescription = speedCd }
            .defaultMinSize(minWidth = 40.dp, minHeight = 36.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = if (compact) 11.5.sp else 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = WeiboOrange,
        )
    }
}
