package com.pocketweibo.ui.screens.topics

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.prefs.DiscoverDensity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.ListPostImageIndicator
import com.pocketweibo.ui.components.SelectableCopyDialog
import com.pocketweibo.ui.components.TopicText
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.formatRelativeTime
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.util.postOrCommentBodyForDisplay

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TopicPostItem(
    post: PostWithIdentity,
    removalMode: Boolean,
    selected: Boolean,
    onTopicClick: (String) -> Unit,
    onClick: () -> Unit,
    onToggleSelection: () -> Unit
) {
    var showSelectableCopy by remember { mutableStateOf(false) }
    val displayName = identityDisplayName(post.identityName)
    val voiceOnlyLabel = stringResource(R.string.comment_body_voice_only)
    val body = postOrCommentBodyForDisplay(post.content, post.audioPath, voiceOnlyLabel)
    val context = LocalContext.current
    val colors = PocketTheme.colors
    val discoverStyle = PocketTheme.style.discover
    val metrics = densityMetrics(discoverStyle.density)
    val compact = discoverStyle.density == DiscoverDensity.COMPACT
    val time = context.resources.formatRelativeTime(post.createdAt, RelativeTimePreset.FeedCard)
    val rowClick = if (removalMode) onToggleSelection else onClick
    val rowLongClick: (() -> Unit)? = if (removalMode) null else ({ showSelectableCopy = true })
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = metrics.verticalGap)
                .combinedClickable(onClick = rowClick, onLongClick = rowLongClick),
            shape = RoundedCornerShape(metrics.corner),
            color = if (removalMode && selected) colors.accentSoft else colors.card
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(metrics.cardPadding),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
            ) {
                Avatar(
                    name = displayName,
                    color = colors.avatarDefault,
                    size = if (compact) 32.dp else 36.dp,
                    avatarResName = post.identityAvatarResName,
                    customAvatarUri = post.identityCustomAvatarUri
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(text = time, fontSize = 11.sp, color = colors.textTertiary)
                    }
                    TopicText(
                        text = body,
                        onTopicClick = if (removalMode) { { onToggleSelection() } } else onTopicClick,
                        onClick = rowClick,
                        onLongClick = rowLongClick,
                        style = TextStyle(fontSize = 13.sp, color = colors.textPrimary),
                        maxLines = if (compact) 3 else 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = if (compact) 3.dp else 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (compact) 5.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.count_comments, post.commentCount),
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ListPostImageIndicator(imageUris = post.imageUris)
                        if (removalMode && selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.topics_post_selected_cd),
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
        if (showSelectableCopy) {
            SelectableCopyDialog(
                body = body,
                onDismiss = { showSelectableCopy = false },
                title = null
            )
        }
    }
}
