package com.pocketweibo.ui.components

import android.media.MediaPlayer
import android.media.PlaybackParams
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.media.CommentAttachmentStorage
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.audioPlaybackSpeedLabel
import com.pocketweibo.ui.util.nextAudioPlaybackSpeed
import kotlinx.coroutines.Dispatchers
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

    val playCd = stringResource(R.string.post_audio_play_cd)
    val pauseCd = stringResource(R.string.post_audio_pause_cd)
    val badge = stringResource(R.string.post_audio_badge)
    val speedLabel = audioPlaybackSpeedLabel(speed)
    val speedCd = stringResource(R.string.post_audio_speed_cd, speedLabel)

    Row(
        modifier = modifier
            .background(WeiboOrange.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        Box(
            modifier = Modifier
                .padding(end = 4.dp)
                .clip(RoundedCornerShape(50))
                .background(WeiboOrange.copy(alpha = 0.16f))
                .clickable(role = Role.Button) {
                    val next = nextAudioPlaybackSpeed(speed)
                    speed = next
                    if (playing) applyAudioPlaybackSpeed(readyPlayer, next)
                }
                .semantics { contentDescription = speedCd }
                .defaultMinSize(minWidth = 40.dp, minHeight = 36.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = speedLabel,
                fontSize = if (compact) 11.5.sp else 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = WeiboOrange,
            )
        }
        IconButton(
            onClick = {
                if (playing) {
                    readyPlayer.pause()
                    playing = false
                } else {
                    applyAudioPlaybackSpeed(readyPlayer, speed)
                    readyPlayer.start()
                    playing = true
                }
            },
        ) {
            Icon(
                imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (playing) pauseCd else playCd,
                tint = WeiboOrange,
            )
        }
    }
}
