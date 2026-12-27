package com.pocketweibo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.WeiboOrange

/** F-147: one shared indent for every reply; replies of replies never nest deeper. */
internal val COMMENT_REPLY_INDENT: Dp = 22.dp
internal val COMMENT_CARD_SHAPE = RoundedCornerShape(12.dp)

/** Ids of all comments in the post that are themselves replies to another comment. */
internal fun commentReplyIds(comments: List<CommentWithIdentity>): Set<Long> =
    comments.filter { it.replyingToCommentId != null }.map { it.id }.toSet()

/** Single-level indent: root comments stay at [base], every reply shifts right once. */
internal fun commentCardStartPadding(base: Dp, replyingToCommentId: Long?): Dp =
    base + if (replyingToCommentId != null) COMMENT_REPLY_INDENT else 0.dp

/**
 * F-147: only replies to replies show an inline `@<name>` mention; plain replies to a root comment
 * and root comments show none. A deleted parent (no joined name) keeps the generic deleted label.
 */
internal fun inlineReplyMention(
    comment: CommentWithIdentity,
    replyCommentIds: Set<Long>,
    deletedParentLabel: String,
    anonymousLabel: String
): String? {
    val parentId = comment.replyingToCommentId ?: return null
    val rawName = comment.replyingToIdentityName
    if (rawName.isNullOrBlank()) return "@$deletedParentLabel"
    if (parentId !in replyCommentIds) return null
    val displayName = if (AnonymousIdentity.isAnonymous(rawName)) anonymousLabel else rawName
    return "@$displayName"
}

/** Inline mention + one space + body, with no line break; the mention uses the accent color. */
internal fun commentBodyWithInlineMention(
    body: String,
    mention: String?,
    mentionColor: Color
): AnnotatedString = buildAnnotatedString {
    if (!mention.isNullOrBlank()) {
        withStyle(SpanStyle(color = mentionColor)) { append(mention) }
        append(" ")
    }
    append(body)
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

/** One full-width row in the shared comment long-press action sheet (F-069 / F-147). */
@Composable
internal fun CommentActionRow(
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

/** Localized labels needed by [inlineReplyMention] inside composables. */
@Composable
internal fun rememberInlineReplyLabels(): Pair<String, String> =
    stringResource(R.string.comment_reply_mention_deleted) to
        stringResource(R.string.anonymous_identity_name)
