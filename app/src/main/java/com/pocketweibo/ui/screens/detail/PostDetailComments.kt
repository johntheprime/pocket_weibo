package com.pocketweibo.ui.screens.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.PostAudioPlayerBar
import com.pocketweibo.ui.components.RelativeTimeText
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.copyPlainToClipboard
import com.pocketweibo.ui.util.postOrCommentBodyForDisplay
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.theme.GrayDark
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.theme.postTextStyle

private const val COMMENT_VOICE_MAX_RECORD_MS = 120_000L

@Composable
internal fun CommentsHeader(
    commentCount: Int,
    comments: List<CommentWithIdentity>
) {
    val context = LocalContext.current
    val voiceOnlyLabel = stringResource(R.string.comment_body_voice_only)
    val header = stringResource(R.string.comments_header)
    val copyAllCd = stringResource(R.string.comments_copy_all_cd)
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 10.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = header,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = primaryText
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = if (commentCount > 0) WeiboOrange.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
        ) {
            Text(
                text = commentCount.toString(),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (commentCount > 0) WeiboOrange else secondaryText,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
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

@Composable
internal fun CommentsEmptyState(onWriteFirst: () -> Unit) {
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 2.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(WeiboOrange.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = null,
                    tint = WeiboOrange,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = stringResource(R.string.comments_empty_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = stringResource(R.string.comments_empty_subtitle),
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = secondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            Button(
                onClick = onWriteFirst,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WeiboOrange,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.comments_write_first),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun CommentCard(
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
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    // F-069: long press opens the action sheet (copy / hide) instead of copying directly.
                    if (onHideClick != null) showActionsSheet = true else copyComment()
                }
            ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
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
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }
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
internal fun HiddenCommentsFold(
    hiddenComments: List<CommentWithIdentity>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRestore: (Long) -> Unit
) {
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleExpanded),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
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
