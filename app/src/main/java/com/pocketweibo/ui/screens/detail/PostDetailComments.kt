package com.pocketweibo.ui.screens.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.CommentReplyButton
import com.pocketweibo.ui.components.CommentReplyHintLine
import com.pocketweibo.ui.components.PostAudioPlayerBar
import com.pocketweibo.ui.components.RelativeTimeText
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.SurfaceRole
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.theme.postTextStyle
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.copyPlainToClipboard
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.util.postOrCommentBodyForDisplay

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun CommentCard(
    comment: CommentWithIdentity,
    onHideClick: (() -> Unit)? = null,
    onRestoreClick: (() -> Unit)? = null,
    onReplyClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = PocketTheme.colors
    val clipLabel = stringResource(R.string.clipboard_label_comment)
    val copiedToast = stringResource(R.string.toast_comment_copied)
    val copyActionLabel = stringResource(R.string.comment_action_copy)
    val hideActionLabel = stringResource(R.string.comment_action_hide)
    val replyActionLabel = stringResource(R.string.comment_action_reply)
    val displayName = identityDisplayName(comment.identityName)
    val voiceOnlyLabel = stringResource(R.string.comment_body_voice_only)
    val bodyDisplay = postOrCommentBodyForDisplay(comment.content, comment.audioPath, voiceOnlyLabel)
    var showActionsSheet by remember { mutableStateOf(false) }
    val copyComment: () -> Unit = {
        context.copyPlainToClipboard(clipLabel, bodyDisplay, toast = copiedToast)
    }
    val primaryText = colors.textPrimary
    val secondaryText = colors.textSecondary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .detailCard(RoundedCornerShape(16.dp), role = SurfaceRole.COMMENT)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    // F-069: long press opens the action sheet (copy / hide) instead of copying directly.
                    if (onHideClick != null) showActionsSheet = true else copyComment()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .alpha(if (onRestoreClick != null) 0.62f else 1f),
            verticalAlignment = Alignment.Top
        ) {
            Avatar(
                name = displayName,
                color = colors.avatarDefault,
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
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }
                CommentReplyHintLine(
                    comment = comment,
                    color = colors.accent,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = bodyDisplay,
                    style = postTextStyle(
                        TextStyle(
                            fontSize = 14.5.sp,
                            color = primaryText,
                            lineHeight = 22.sp
                        )
                    ),
                    modifier = Modifier.padding(top = 5.dp)
                )
                if (comment.audioPath.isNotBlank()) {
                    PostAudioPlayerBar(
                        relativeAudioPath = comment.audioPath,
                        modifier = Modifier.padding(top = 8.dp),
                        compact = true,
                    )
                }
                if (onReplyClick != null) {
                    CommentReplyButton(
                        onClick = onReplyClick,
                        color = colors.accent,
                        modifier = Modifier.padding(top = 2.dp)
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
                            color = colors.accent,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
    if (onHideClick != null && showActionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showActionsSheet = false },
            containerColor = colors.surface
        ) {
            if (onReplyClick != null) {
                CommentActionRow(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Reply,
                            contentDescription = null,
                            tint = colors.textPrimary,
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
                        tint = colors.textPrimary,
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
                        tint = colors.textPrimary,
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
            color = PocketTheme.colors.textPrimary,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

/**
 * F-069: collapsed bar at the bottom of the comment list counting hidden comments.
 * Tapping expands the hidden comments inline; each offers a restore action.
 */
@Composable
internal fun HiddenCommentsFold(
    hiddenComments: List<CommentWithIdentity>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRestore: (Long) -> Unit
) {
    val secondaryText = PocketTheme.colors.textSecondary
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 4.dp)
                .detailCard(RoundedCornerShape(14.dp), role = SurfaceRole.COMMENT)
                .clickable(onClick = onToggleExpanded)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (expanded) {
                        stringResource(R.string.comments_hidden_expanded, hiddenComments.size)
                    } else {
                        stringResource(R.string.comments_hidden_collapsed, hiddenComments.size)
                    },
                    fontSize = 13.sp,
                    color = secondaryText,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (expanded) {
            hiddenComments.forEach { comment ->
                CommentCard(
                    comment = comment,
                    onRestoreClick = { onRestore(comment.id) }
                )
            }
        }
    }
}

internal fun sharePost(context: Context, authorName: String, content: String) {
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
