package com.pocketweibo.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.data.prefs.ActionButtonStyle
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.SurfaceRole
import com.pocketweibo.ui.theme.surfaceColorFor
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.formatReminderFireAt
import com.pocketweibo.ui.util.identityDisplayName

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostCard(
    post: PostWithIdentity,
    onCommentClick: () -> Unit,
    onRemindClick: () -> Unit,
    onShareClick: () -> Unit,
    onPostClick: () -> Unit,
    /** Opening a hashtag in the body navigates to that topic. */
    onTopicClick: (String) -> Unit = {},
    /** List feeds are text-first; images remain visible in post detail. */
    showPostImages: Boolean = false,
    /** FP-P3: small thumbnail strip (≤ 3) instead of the image badge. */
    showThumbnails: Boolean = false,
    /** Next pending reminder for this post; shows an orange badge when non-null. */
    reminderFireAtMillis: Long? = null,
    /** Search terms to highlight in the author name and body. */
    highlightKeywords: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    val cardStyle = PocketTheme.style.postCard
    val cardSurface = surfaceColorFor(SurfaceRole.POST_LIST)
    var showSelectableCopy by remember { mutableStateOf(false) }
    val displayName = identityDisplayName(post.identityName)
    val reminderLabel = reminderFireAtMillis?.let {
        LocalContext.current.resources.formatReminderFireAt(it)
    }
    val hasStoredImages = remember(post.id, post.imageUris) {
        PostAttachmentStorage.parseStoredPaths(post.imageUris).isNotEmpty()
    }
    val showPinBadge = cardStyle.showPinnedBadge && post.isPinned
    val showImageBadge = !showPostImages && !showThumbnails && hasStoredImages && cardStyle.showImageIndicator
    val showReminderBadge = reminderLabel != null && cardStyle.showReminderBadge
    val hasMetaRow = cardStyle.showTimestamp || showPinBadge || showImageBadge || showReminderBadge
    val showHeader = cardStyle.showAvatar || cardStyle.showAuthor || hasMetaRow
    val showActions = cardStyle.showActionRow &&
        (cardStyle.showShareAction || cardStyle.showRemindAction || cardStyle.showCommentAction)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardSurface, RoundedCornerShape(shapes.cardCorner))
                .combinedClickable(
                    onClick = onPostClick,
                    onLongClick = { showSelectableCopy = true }
                )
                .padding(shapes.cardPadding)
        ) {
            if (showHeader) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    if (cardStyle.showAvatar) {
                        Avatar(
                            name = displayName,
                            color = colors.avatarDefault,
                            size = 40.dp,
                            avatarResName = post.identityAvatarResName,
                            customAvatarUri = post.identityCustomAvatarUri
                        )
                    }
                    if (cardStyle.showAuthor || hasMetaRow) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = if (cardStyle.showAvatar) 10.dp else 0.dp)
                        ) {
                            if (cardStyle.showAuthor) {
                                if (highlightKeywords.isEmpty()) {
                                    Text(
                                        text = displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    HighlightText(
                                        text = displayName,
                                        keywords = highlightKeywords,
                                        style = TextStyle(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (hasMetaRow) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(
                                        top = if (cardStyle.showAuthor) 2.dp else 0.dp
                                    )
                                ) {
                                    if (cardStyle.showTimestamp) {
                                        RelativeTimeText(
                                            timestamp = post.createdAt,
                                            preset = RelativeTimePreset.FeedCard,
                                            fontSize = 11.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                    if (showPinBadge) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier
                                                .padding(start = 4.dp)
                                                .size(14.dp)
                                        )
                                    }
                                    if (showImageBadge) {
                                        ListPostImageIndicator(
                                            imageUris = post.imageUris,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }
                                    if (showReminderBadge && reminderLabel != null) {
                                        ReminderBadge(
                                            label = reminderLabel,
                                            modifier = Modifier
                                                .padding(start = 4.dp)
                                                .weight(1f, fill = false)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TopicText(
                text = post.content,
                onTopicClick = onTopicClick,
                onClick = onPostClick,
                onLongClick = { showSelectableCopy = true },
                highlightKeywords = highlightKeywords,
                style = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                ),
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = if (showHeader) 8.dp else 0.dp)
            )

            if (showThumbnails && !showPostImages && hasStoredImages) {
                PostThumbnailStrip(
                    imageUris = post.imageUris,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (showPostImages && hasStoredImages) {
                PostImageGallery(
                    imageUris = post.imageUris,
                    maxHeight = 88.dp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (showActions) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (cardStyle.showShareAction) {
                        ActionButton(
                            icon = Icons.Default.Share,
                            text = stringResource(R.string.action_repost),
                            count = null,
                            buttonStyle = cardStyle.actionButtonStyle,
                            onClick = onShareClick
                        )
                    }
                    if (cardStyle.showShareAction &&
                        (cardStyle.showRemindAction || cardStyle.showCommentAction)
                    ) {
                        Spacer(modifier = Modifier.width(ActionButtonSpacing))
                    }
                    if (cardStyle.showRemindAction) {
                        ActionButton(
                            icon = Icons.Default.Schedule,
                            text = stringResource(R.string.post_card_remind_cd),
                            count = null,
                            buttonStyle = cardStyle.actionButtonStyle,
                            onClick = onRemindClick
                        )
                    }
                    if (cardStyle.showRemindAction && cardStyle.showCommentAction) {
                        Spacer(modifier = Modifier.width(ActionButtonSpacing))
                    }
                    if (cardStyle.showCommentAction) {
                        ActionButton(
                            icon = Icons.Default.ChatBubbleOutline,
                            text = stringResource(R.string.action_comment),
                            count = post.commentCount,
                            buttonStyle = cardStyle.actionButtonStyle,
                            onClick = onCommentClick
                        )
                    }
                }
            }
        }
        if (showSelectableCopy) {
            SelectableCopyDialog(
                body = post.content,
                onDismiss = { showSelectableCopy = false }
            )
        }
    }
}

@Composable
private fun ReminderBadge(label: String, modifier: Modifier = Modifier) {
    val colors = PocketTheme.colors
    val badgeCd = stringResource(R.string.post_card_reminder_badge_cd, label)
    Row(
        modifier = modifier
            .background(colors.accentSoft, RoundedCornerShape(4.dp))
            .semantics(mergeDescendants = true) { contentDescription = badgeCd }
            .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = colors.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 2.dp)
        )
    }
}

/** Keeps action icons on one vertical line across cards; counts sit in this slot right-aligned. */
private val ActionButtonCountSlotWidth = 20.dp
private val ActionButtonSpacing = 10.dp

@Composable
private fun ActionButton(
    icon: ImageVector,
    text: String,
    count: Int? = null,
    isLiked: Boolean = false,
    buttonStyle: ActionButtonStyle = ActionButtonStyle.ICON_ONLY,
    onClick: () -> Unit
) {
    val colors = PocketTheme.colors
    val shapes = PocketTheme.shapes
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = interactionSource.collectIsPressedAsState().value
    val tint = if (isLiked) colors.likeActive else colors.textSecondary
    val labelCd = if (count != null && count > 0) "$text $count" else text

    Row(
        modifier = Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .background(
                if (isPressed) colors.pressedOverlay else Color.Transparent,
                shape = RoundedCornerShape(shapes.controlCorner)
            )
            .semantics(mergeDescendants = true) { contentDescription = labelCd }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        if (buttonStyle == ActionButtonStyle.ICON_WITH_LABEL) {
            Text(
                text = text,
                fontSize = 12.sp,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp)
            )
            if (count != null && count > 0) {
                Text(
                    text = count.toString(),
                    fontSize = 11.sp,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 3.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .width(ActionButtonCountSlotWidth)
                    .padding(start = 2.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (count != null && count > 0) {
                    Text(
                        text = count.toString(),
                        fontSize = 11.sp,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}
