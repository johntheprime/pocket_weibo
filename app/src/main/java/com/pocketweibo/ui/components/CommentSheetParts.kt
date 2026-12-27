package com.pocketweibo.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.local.entity.IdentityEntity
import androidx.compose.ui.graphics.lerp
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.SurfaceRole
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.theme.postTextStyle
import com.pocketweibo.ui.theme.surfaceColorFor
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.copyPlainToClipboard
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.util.postOrCommentBodyForDisplay
import java.io.File

/** F-111: comment sheet surfaces follow the theme and the customizable comment tint. */
@Composable
internal fun commentSheetPanelColor(): Color {
    val colors = PocketTheme.colors
    return lerp(colors.background, surfaceColorFor(SurfaceRole.COMMENT), 0.55f)
}

@Composable
internal fun commentSheetDockColor(): Color = PocketTheme.colors.surface

@Composable
private fun commentSheetCardColor(): Color = surfaceColorFor(SurfaceRole.COMMENT)

@Composable
internal fun commentSheetHairlineColor(): Color = PocketTheme.colors.divider.copy(alpha = 0.8f)

@Composable
internal fun CommentSheetHeader(
    /** `null` while comments are loading: no count pill until the real count is known. */
    commentCount: Int?,
    onDismiss: () -> Unit,
    onJumpToPost: (() -> Unit)? = null
) {
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.comment_sheet_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = primaryText
        )
        if (commentCount != null) {
            Spacer(modifier = Modifier.width(8.dp))
            val hasComments = commentCount > 0
            Surface(
                shape = RoundedCornerShape(50),
                color = if (hasComments) WeiboOrange.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
            ) {
                Text(
                    text = commentCount.toString(),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasComments) WeiboOrange else secondaryText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        if (onJumpToPost != null) {
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(50))
                    .background(WeiboOrange.copy(alpha = 0.10f))
                    .clickable(role = Role.Button, onClick = onJumpToPost)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.VerticalAlignTop,
                    contentDescription = null,
                    tint = WeiboOrange,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.comment_sheet_jump_to_post),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WeiboOrange,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.close_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun CommentSheetEmptyState() {
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = commentSheetCardColor(),
        border = BorderStroke(1.dp, commentSheetHairlineColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(WeiboOrange.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = null,
                    tint = WeiboOrange,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = stringResource(R.string.comments_empty_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = stringResource(R.string.comments_empty_subtitle),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = secondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

@Composable
internal fun CommentSheetComposerDock(
    activeIdentity: IdentityEntity?,
    commentText: String,
    onCommentTextChange: (String) -> Unit,
    preparedVoiceFile: File?,
    onClearVoiceDraft: () -> Unit,
    isRecording: Boolean,
    onCancelRecording: () -> Unit,
    onMicClick: () -> Unit,
    sendEnabled: Boolean,
    onSend: () -> Unit,
    replyTargetName: String? = null,
    onCancelReply: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(commentSheetDockColor())
            .imePadding()
            .navigationBarsPadding()
            .padding(bottom = 8.dp)
    ) {
        Divider(thickness = 0.5.dp, color = commentSheetHairlineColor())
        if (activeIdentity == null) {
            Text(
                text = stringResource(R.string.compose_no_identity_hint),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            )
        } else {
            val displayName = identityDisplayName(activeIdentity.name)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(
                    name = displayName,
                    color = Color(0xFF4A90D9),
                    size = 24.dp,
                    avatarResName = activeIdentity.avatarResName,
                    customAvatarUri = activeIdentity.customAvatarUri
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = stringResource(R.string.comment_as_identity, displayName),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            CommentVoiceComposerBar(
                text = commentText,
                onTextChange = onCommentTextChange,
                commentHint = stringResource(R.string.comment_hint),
                preparedVoiceFile = preparedVoiceFile,
                voiceReadyLabel = stringResource(R.string.compose_voice_ready),
                onClearVoiceDraft = onClearVoiceDraft,
                isRecording = isRecording,
                onMicClick = onMicClick,
                onCancelRecording = onCancelRecording,
                micContentDescription = stringResource(R.string.compose_voice_cd),
                sendContentDescription = stringResource(R.string.comment_send_cd),
                sendEnabled = sendEnabled,
                onSend = onSend,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 6.dp, bottom = 2.dp),
                textFieldShape = RoundedCornerShape(22.dp),
                textMaxLines = 6,
                replyTargetName = replyTargetName,
                onCancelReply = onCancelReply,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun CommentSheetItem(
    comment: CommentWithIdentity,
    replyCommentIds: Set<Long>,
    isOwnComment: Boolean,
    canDeleteComment: Boolean,
    onDelete: () -> Unit,
    onReplyClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipLabel = stringResource(R.string.clipboard_label_comment)
    val copiedToast = stringResource(R.string.toast_comment_copied)
    val copyActionLabel = stringResource(R.string.comment_action_copy)
    val replyActionLabel = stringResource(R.string.comment_action_reply)
    val deleteActionLabel = stringResource(R.string.delete)
    val displayName = identityDisplayName(comment.identityName)
    val voiceOnlyLabel = stringResource(R.string.comment_body_voice_only)
    val bodyDisplay = postOrCommentBodyForDisplay(comment.content, comment.audioPath, voiceOnlyLabel)
    val (deletedParentLabel, anonymousLabel) = rememberInlineReplyLabels()
    val mention = inlineReplyMention(comment, replyCommentIds, deletedParentLabel, anonymousLabel)
    val annotatedBody = commentBodyWithInlineMention(bodyDisplay, mention, WeiboOrange)
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    var showActionsSheet by remember { mutableStateOf(false) }
    val copyComment: () -> Unit = {
        context.copyPlainToClipboard(clipLabel, bodyDisplay, toast = copiedToast)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = commentCardStartPadding(12.dp, comment.replyingToCommentId),
                end = 12.dp,
                top = 2.dp,
                bottom = 2.dp
            )
            .combinedClickable(
                onClick = {},
                onLongClick = { showActionsSheet = true }
            ),
        shape = COMMENT_CARD_SHAPE,
        color = commentSheetCardColor(),
        border = BorderStroke(1.dp, commentSheetHairlineColor())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp)
        ) {
            Avatar(
                name = displayName,
                color = Color(0xFF4A90D9),
                size = 36.dp,
                avatarResName = comment.identityAvatarResName,
                customAvatarUri = comment.identityCustomAvatarUri
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = displayName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    RelativeTimeText(
                        timestamp = comment.createdAt,
                        preset = RelativeTimePreset.CommentSheet,
                        fontSize = 11.5.sp,
                        color = secondaryText
                    )
                }
                Text(
                    text = annotatedBody,
                    style = postTextStyle(
                        TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = primaryText
                        )
                    ),
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (comment.audioPath.isNotBlank()) {
                    PostAudioPlayerBar(
                        relativeAudioPath = comment.audioPath,
                        modifier = Modifier.padding(top = 6.dp),
                        compact = true,
                    )
                }
                // F-012 / F-101 / F-148: own comments within 48 h delete on a single tap.
                if (isOwnComment && canDeleteComment) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDelete,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = WeiboOrange,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = deleteActionLabel,
                                fontSize = 12.sp,
                                color = WeiboOrange
                            )
                        }
                    }
                }
            }
        }
    }
    if (showActionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showActionsSheet = false },
            containerColor = PocketTheme.colors.surface
        ) {
            if (onReplyClick != null) {
                CommentActionRow(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Reply,
                            contentDescription = null,
                            tint = PocketTheme.colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = replyActionLabel,
                    onClick = {
                        showActionsSheet = false
                        onReplyClick()
                    }
                )
            }
            CommentActionRow(
                icon = {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = PocketTheme.colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = copyActionLabel,
                onClick = {
                    showActionsSheet = false
                    copyComment()
                }
            )
        }
    }
}
