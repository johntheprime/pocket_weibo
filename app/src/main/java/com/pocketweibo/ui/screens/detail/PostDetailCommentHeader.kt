package com.pocketweibo.ui.screens.detail

import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.CommentCtaStyle
import com.pocketweibo.data.prefs.IconTextMode
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.SurfaceRole
import com.pocketweibo.ui.theme.surfaceColorFor
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.TextButton
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.copyPlainToClipboard
import com.pocketweibo.ui.util.postOrCommentBodyForDisplay

@Composable
internal fun CommentsHeader(
    commentCount: Int,
    comments: List<CommentWithIdentity>
) {
    val context = LocalContext.current
    val voiceOnlyLabel = stringResource(R.string.comment_body_voice_only)
    val header = stringResource(R.string.comments_header)
    val copyAllCd = stringResource(R.string.comments_copy_all_cd)
    val colors = PocketTheme.colors
    val actionMode = PocketTheme.style.postDetail.actionButtonStyle
    val showTitle = actionMode != IconTextMode.ICON_ONLY
    val primaryText = colors.textPrimary
    val secondaryText = colors.textSecondary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 10.dp,
                top = if (showTitle) 20.dp else 12.dp,
                bottom = if (showTitle) 8.dp else 4.dp
            )
            .semantics(mergeDescendants = true) {
                contentDescription = context.getString(R.string.comments_header_count_cd, header, commentCount)
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!showTitle) {
            Icon(
                imageVector = Icons.Default.ChatBubbleOutline,
                contentDescription = null,
                tint = if (commentCount > 0) colors.accent else colors.textTertiary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        } else {
            Text(
                text = header,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = if (commentCount > 0) WeiboOrange.copy(alpha = 0.12f)
            else colors.textSecondary.copy(alpha = 0.10f)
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
            val copyAllLabel = stringResource(R.string.comments_copy_all)
            val showIcon = actionMode != IconTextMode.TEXT_ONLY
            val showText = actionMode != IconTextMode.ICON_ONLY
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
                contentPadding = PaddingValues(horizontal = if (showText) 8.dp else 7.dp, vertical = 4.dp),
                modifier = Modifier.semantics { contentDescription = copyAllCd }
            ) {
                if (showIcon) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = WeiboOrange,
                        modifier = Modifier.size(if (showText) 15.dp else 19.dp)
                    )
                }
                if (showIcon && showText) Spacer(modifier = Modifier.width(5.dp))
                if (showText) {
                    Text(
                        text = copyAllLabel,
                        color = WeiboOrange,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * F-112: compact empty-comments card (≤ 3 rows) with a noticeable default button. Replaces the
 * old tall four-row block that left too much dead space above the docked composer.
 */
@Composable
internal fun CommentsEmptyState(onWriteFirst: () -> Unit) {
    val colors = PocketTheme.colors
    val detailStyle = PocketTheme.style.postDetail
    val ctaStyle = detailStyle.commentCtaStyle
    val actionMode = detailStyle.actionButtonStyle
    val writeFirstLabel = stringResource(R.string.comments_write_first)
    if (ctaStyle == CommentCtaStyle.HIDDEN) {
        Text(
            text = stringResource(R.string.comments_empty_title),
            fontSize = 13.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
        return
    }
    val prominent = ctaStyle == CommentCtaStyle.PROMINENT
    val showIcon = actionMode != IconTextMode.TEXT_ONLY
    val showText = actionMode != IconTextMode.ICON_ONLY
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 2.dp)
            .detailCard(RoundedCornerShape(16.dp), role = SurfaceRole.COMMENT)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(colors.accentSoft, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.comments_empty_title),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.comments_empty_subtitle),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }
            val buttonModifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .semantics { contentDescription = writeFirstLabel }
            if (prominent) {
                Button(
                    onClick = onWriteFirst,
                    modifier = buttonModifier,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    if (showIcon) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (showIcon && showText) Spacer(modifier = Modifier.width(6.dp))
                    if (showText) {
                        Text(
                            text = writeFirstLabel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onWriteFirst,
                    modifier = buttonModifier,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accent)
                ) {
                    if (showIcon) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (showIcon && showText) Spacer(modifier = Modifier.width(6.dp))
                    if (showText) {
                        Text(
                            text = writeFirstLabel,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
