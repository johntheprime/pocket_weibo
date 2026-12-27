package com.pocketweibo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.identityDisplayName

/**
 * Flat-list reply hint: every comment (including replies of replies) sits at the same level, and
 * this line marks which comment it replied to. A missing parent name means the parent was deleted.
 */
@Composable
internal fun CommentReplyHintLine(
    comment: CommentWithIdentity,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (comment.replyingToCommentId == null) return
    val text = if (comment.replyingToIdentityName.isNullOrBlank()) {
        stringResource(R.string.comment_reply_hint_deleted)
    } else {
        stringResource(
            R.string.comment_reply_hint,
            identityDisplayName(comment.replyingToIdentityName)
        )
    }
    Row(
        modifier = modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.SubdirectoryArrowRight,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = text,
            fontSize = 11.5.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Inline reply affordance shown on every visible comment, allowing infinitely deep flat replies. */
@Composable
internal fun CommentReplyButton(
    onClick: () -> Unit,
    color: Color,
    modifier: Modifier = Modifier
) {
    val label = stringResource(R.string.comment_action_reply)
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Default.Reply,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, fontSize = 12.sp, color = color)
    }
}

/** Composer chip showing the comment currently being replied to, with a one-tap cancel. */
@Composable
internal fun ReplyTargetChip(
    targetName: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = WeiboOrange.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, WeiboOrange.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Reply,
                contentDescription = null,
                tint = WeiboOrange,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.comment_replying_to, targetName),
                fontSize = 12.sp,
                color = WeiboOrange,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onCancel,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.comment_reply_cancel_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
