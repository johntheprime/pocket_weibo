package com.pocketweibo.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.CommentCtaStyle
import com.pocketweibo.data.prefs.IconTextMode
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.SurfaceRole

/**
 * F-131: a subtle inset rule with breathing room above and below separates the official post
 * from the comments section. Without it the post card and the first comment / empty card
 * nearly touched, making the two sections read as one coupled block.
 */
@Composable
internal fun CommentsSectionDivider() {
    val colors = PocketTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(0.5.dp)
                .background(colors.divider.copy(alpha = 0.7f))
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

internal data class CommentHeaderCounts(
    val visible: Int,
    val hidden: Int
) {
    val total: Int get() = visible + hidden
    val hasComments: Boolean get() = total > 0
    val hasHidden: Boolean get() = hidden > 0
}

internal fun commentHeaderCounts(visibleCount: Int, hiddenCount: Int): CommentHeaderCounts =
    CommentHeaderCounts(
        visible = visibleCount.coerceAtLeast(0),
        hidden = hiddenCount.coerceAtLeast(0)
    )

/**
 * F-131: the comment section header. Symbol-only by default: a flat glyph + count label aligned
 * with the comment cards, with no underline (the short rule under the bubble read as a stray
 * artifact). Title modes keep the "Comments" label and a soft count pill. A zero count is never
 * rendered in any presentation mode.
 * Hidden comments (F-069 fold): when any comment is hidden, the count separates visible and
 * hidden totals, and the accessibility label spells out shown, hidden and total counts.
 */
@Composable
internal fun CommentsHeader(visibleCommentCount: Int, hiddenCommentCount: Int = 0) {
    val context = LocalContext.current
    val colors = PocketTheme.colors
    val headerMode = PocketTheme.style.postDetail.commentHeaderStyle
    val header = stringResource(R.string.comments_header)
    val showTitle = headerMode != IconTextMode.ICON_ONLY
    val showIcon = headerMode != IconTextMode.TEXT_ONLY
    val counts = commentHeaderCounts(visibleCommentCount, hiddenCommentCount)
    val hasComments = counts.hasComments
    val countText = if (counts.hasHidden) {
        context.getString(
            R.string.comments_header_count_split,
            counts.visible,
            counts.hidden
        )
    } else {
        counts.total.toString()
    }
    val description = when {
        counts.hasHidden -> context.getString(
            R.string.comments_header_count_hidden_cd,
            header,
            counts.visible,
            counts.hidden,
            counts.total
        )
        hasComments -> context.getString(
            R.string.comments_header_count_cd,
            header,
            counts.total
        )
        else -> header
    }
    val iconTint = if (hasComments) colors.accent else colors.textTertiary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (showTitle) 16.dp else 26.dp,
                end = if (showTitle) 16.dp else 12.dp,
                bottom = 8.dp
            )
            .semantics(mergeDescendants = true) {
                contentDescription = description
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcon && !showTitle) {
            // Flat section label aligned with the comment card content (12dp card margin +
            // 14dp card padding), so it reads as the head of the list below it.
            Icon(
                imageVector = Icons.Default.ChatBubbleOutline,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp)
            )
            if (hasComments) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = countText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = iconTint
                )
            }
        } else {
            if (showIcon) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            if (showIcon && showTitle) Spacer(modifier = Modifier.width(7.dp))
            if (showTitle) {
                Text(
                    text = header,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                if (hasComments) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.accentSoft
                    ) {
                        Text(
                            text = countText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * F-111 / F-131: compact empty-comments card (≤ 3 rows) with a noticeable default button.
 * F-131: when the comment CTA style is HIDDEN, render nothing at all — the section is meant to
 * be invisible (only the docked composer remains), so no "no comments yet" hint is shown.
 */
@Composable
internal fun CommentsEmptyState(onWriteFirst: () -> Unit) {
    val colors = PocketTheme.colors
    val detailStyle = PocketTheme.style.postDetail
    val ctaStyle = detailStyle.commentCtaStyle
    if (ctaStyle == CommentCtaStyle.HIDDEN) return
    val actionMode = detailStyle.actionButtonStyle
    val writeFirstLabel = stringResource(R.string.comments_write_first)
    val prominent = ctaStyle == CommentCtaStyle.PROMINENT
    val showIcon = actionMode != IconTextMode.TEXT_ONLY
    val showText = actionMode != IconTextMode.ICON_ONLY
    // Only one chat bubble is needed in the empty state: the hint in text modes, the CTA in icon-only.
    val showHintIcon = showText
    val showButtonIcon = showIcon && !showText
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .detailCard(RoundedCornerShape(16.dp), role = SurfaceRole.COMMENT)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showHintIcon) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(colors.accentSoft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.comments_empty_title),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.comments_empty_subtitle),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            val buttonModifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .heightIn(min = 44.dp)
                .semantics { contentDescription = writeFirstLabel }
            val buttonShape = RoundedCornerShape(14.dp)
            if (prominent) {
                Button(
                    onClick = onWriteFirst,
                    modifier = buttonModifier,
                    shape = buttonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    if (showButtonIcon) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (showText) {
                        Text(
                            text = writeFirstLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onWriteFirst,
                    modifier = buttonModifier,
                    shape = buttonShape,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accent)
                ) {
                    if (showButtonIcon) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (showText) {
                        Text(
                            text = writeFirstLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
