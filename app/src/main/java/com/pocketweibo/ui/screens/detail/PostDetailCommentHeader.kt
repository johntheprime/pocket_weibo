package com.pocketweibo.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

/**
 * The comment section header is symbol-only by default. In that mode a flat glyph + count label
 * is aligned with the comment cards and underlined, so it reads as part of the section rather
 * than a detached capsule. A zero count is never rendered in any presentation mode.
 */
@Composable
internal fun CommentsHeader(commentCount: Int) {
    val context = LocalContext.current
    val colors = PocketTheme.colors
    val headerMode = PocketTheme.style.postDetail.commentHeaderStyle
    val header = stringResource(R.string.comments_header)
    val showTitle = headerMode != IconTextMode.ICON_ONLY
    val showIcon = headerMode != IconTextMode.TEXT_ONLY
    val hasComments = commentCount > 0
    val description = if (hasComments) {
        context.getString(R.string.comments_header_count_cd, header, commentCount)
    } else {
        header
    }
    val iconTint = if (hasComments) colors.accent else colors.textTertiary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (showTitle) 16.dp else 26.dp,
                end = if (showTitle) 16.dp else 12.dp,
                top = if (showTitle) 18.dp else 10.dp,
                bottom = if (showTitle) 8.dp else 2.dp
            )
            .semantics(mergeDescendants = true) {
                contentDescription = description
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcon && !showTitle) {
            // Flat section label aligned with the comment cards; an oval capsule read as
            // floating apart from the list it introduced.
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                    if (hasComments) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = commentCount.toString(),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = iconTint
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .width(22.dp)
                        .height(2.dp)
                        .background(iconTint.copy(alpha = 0.55f), RoundedCornerShape(50))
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
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                if (hasComments) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.accent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = commentCount.toString(),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * F-111: compact empty-comments card (≤ 3 rows) with a noticeable default button. Replaces the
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
    // Only one chat bubble is needed in the empty state: the hint in text modes, the CTA in icon-only.
    val showHintIcon = showText
    val showButtonIcon = showIcon && !showText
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
                if (showHintIcon) {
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
                }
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
