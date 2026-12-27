package com.pocketweibo.ui.screens.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pocketweibo.R
import com.pocketweibo.ui.components.CommentVoiceComposerBar
import java.io.File

@Composable
internal fun PostDetailComposerBar(
    commentText: String,
    onCommentTextChange: (String) -> Unit,
    preparedVoiceFile: File?,
    isRecordingVoice: Boolean,
    onClearVoiceDraft: () -> Unit,
    onMicClick: () -> Unit,
    onCancelRecording: () -> Unit,
    onSend: () -> Unit,
    requestFocusSignal: Int,
    replyTargetName: String? = null,
    onCancelReply: () -> Unit = {}
) {
    Surface(
        color = detailChromeColor(),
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
                onTextChange = onCommentTextChange,
                commentHint = stringResource(R.string.post_detail_comment_hint),
                preparedVoiceFile = preparedVoiceFile,
                voiceReadyLabel = stringResource(R.string.compose_voice_ready),
                onClearVoiceDraft = onClearVoiceDraft,
                isRecording = isRecordingVoice,
                onMicClick = onMicClick,
                onCancelRecording = onCancelRecording,
                micContentDescription = stringResource(R.string.compose_voice_cd),
                sendContentDescription = stringResource(R.string.post_detail_send_cd),
                sendEnabled = canSendComment,
                onSend = onSend,
                requestFocusSignal = requestFocusSignal,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                textFieldShape = RoundedCornerShape(24.dp),
                textMaxLines = 6,
                replyTargetName = replyTargetName,
                onCancelReply = onCancelReply,
            )
        }
    }
}
