package com.pocketweibo.ui.screens.topics

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.ListPostImageIndicator
import com.pocketweibo.ui.components.PocketDropdownMenu
import com.pocketweibo.ui.components.PocketMenuItem
import com.pocketweibo.ui.components.PocketMenuDivider
import com.pocketweibo.ui.components.SelectableCopyDialog
import com.pocketweibo.ui.components.TopicText
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.formatRelativeTime
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.util.postOrCommentBodyForDisplay
import com.pocketweibo.ui.util.stripTopicPrefix
import com.pocketweibo.ui.util.topicKeysForPost

private sealed class TimelineRow {
    data class YearHeader(val year: Int, val count: Int) : TimelineRow()
    data class Post(val post: PostWithIdentity) : TimelineRow()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TopicDetailContent(
    topic: TopicItem,
    posts: List<PostWithIdentity>,
    aliases: Map<String, String>,
    excludedPostIds: Set<Long>,
    mergedSourceKeys: List<String>,
    listState: LazyListState,
    removalMode: Boolean,
    selectedPostIds: Set<Long>,
    onTopicClick: (String) -> Unit,
    onPostClick: (Long) -> Unit,
    onTogglePostSelection: (Long) -> Unit,
    onDiscussAgain: () -> Unit
) {
    val entries = remember(topic.key, posts, aliases, excludedPostIds) {
        posts.filter { post ->
            post.id !in excludedPostIds && topic.key in topicKeysForPost(post.content, aliases)
        }.sortedByDescending { it.createdAt }
    }
    val rows = remember(entries) {
        val result = mutableListOf<TimelineRow>()
        var currentYear = -1
        var yearCount = 0
        for (post in entries) {
            val year = yearOf(post.createdAt)
            if (year != currentYear) {
                if (currentYear != -1) {
                    val index = result.indexOfLast { it is TimelineRow.YearHeader }
                    if (index >= 0) {
                        result[index] = TimelineRow.YearHeader(currentYear, yearCount)
                    }
                }
                currentYear = year
                yearCount = 0
                result.add(TimelineRow.YearHeader(year, 0))
            }
            yearCount += 1
            result.add(TimelineRow.Post(post))
        }
        if (currentYear != -1) {
            val index = result.indexOfLast { it is TimelineRow.YearHeader }
            if (index >= 0) {
                result[index] = TimelineRow.YearHeader(currentYear, yearCount)
            }
        }
        result
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = stringResource(R.string.topics_detail_summary, topic.postCount, topic.identityCount),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (mergedSourceKeys.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.topics_detail_merged,
                            mergedSourceKeys.joinToString("、") { "#$it" }
                        ),
                        fontSize = 11.sp,
                        color = WeiboOrange,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.clickable(onClick = onDiscussAgain),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = WeiboOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.topics_discuss_again),
                        fontSize = 13.sp,
                        color = WeiboOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Divider()
        if (entries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.topics_detail_empty),
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                rows.forEach { row ->
                    when (row) {
                        is TimelineRow.YearHeader -> stickyHeader(key = "year-${row.year}") {
                            Text(
                                text = stringResource(
                                    R.string.topics_year_header,
                                    row.year,
                                    row.count
                                ),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        is TimelineRow.Post -> item(key = "post-${row.post.id}") {
                            TopicPostItem(
                                post = row.post,
                                removalMode = removalMode,
                                selected = row.post.id in selectedPostIds,
                                onTopicClick = onTopicClick,
                                onClick = { onPostClick(row.post.id) },
                                onToggleSelection = { onTogglePostSelection(row.post.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TopicDetailMenu(
    mergedCount: Int,
    excludedCount: Int,
    onMerge: () -> Unit,
    onUnmerge: () -> Unit,
    onRestoreExcluded: () -> Unit,
    onEnterRemoveMode: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.topics_detail_more_cd),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        PocketDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            header = stringResource(R.string.topics_detail_more_cd)
        ) {
            PocketMenuItem(
                text = stringResource(R.string.topics_remove_posts_mode),
                icon = Icons.Default.Delete,
                onClick = {
                    expanded = false
                    onEnterRemoveMode()
                }
            )
            PocketMenuDivider()
            PocketMenuItem(
                text = stringResource(R.string.topics_merge_into),
                icon = Icons.Default.CallMerge,
                onClick = {
                    expanded = false
                    onMerge()
                }
            )
            if (mergedCount > 0) {
                PocketMenuItem(
                    text = stringResource(R.string.topics_unmerge_action, mergedCount),
                    icon = Icons.Default.CallSplit,
                    onClick = {
                        expanded = false
                        onUnmerge()
                    }
                )
            }
            if (excludedCount > 0) {
                PocketMenuItem(
                    text = stringResource(R.string.topics_restore_excluded_action, excludedCount),
                    icon = Icons.Default.Restore,
                    onClick = {
                        expanded = false
                        onRestoreExcluded()
                    }
                )
            }
        }
    }
}

@Composable
internal fun MergeTopicDialog(
    sources: List<TopicItem>,
    topics: List<TopicItem>,
    onDismiss: () -> Unit,
    onMerge: (TopicItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val sourceKeys = remember(sources) { sources.map { it.key }.toSet() }
    val candidates = remember(topics, sourceKeys, query) {
        val q = stripTopicPrefix(query)
        topics.filter { topic ->
            topic.key !in sourceKeys &&
                (q.isEmpty() || topic.displayName.contains(q, ignoreCase = true))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (sources.size == 1) {
                    stringResource(R.string.topics_merge_dialog_title, sources.first().displayName)
                } else {
                    stringResource(R.string.topics_merge_dialog_title_multi, sources.size)
                }
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(
                        if (sources.size == 1) R.string.topics_merge_dialog_hint
                        else R.string.topics_merge_dialog_hint_multi
                    ),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            stringResource(R.string.topics_merge_dialog_search),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                if (candidates.isEmpty()) {
                    Text(
                        text = stringResource(R.string.topics_merge_no_targets),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(candidates, key = { it.key }) { target ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMerge(target) },
                                color = Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${target.displayName}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.topics_merge_target_count,
                                            target.postCount
                                        ),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopicPostItem(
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
    val time = context.resources.formatRelativeTime(post.createdAt, RelativeTimePreset.FeedCard)
    val rowClick = if (removalMode) onToggleSelection else onClick
    val rowLongClick: (() -> Unit)? = if (removalMode) null else ({ showSelectableCopy = true })
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = rowClick, onLongClick = rowLongClick),
            color = if (removalMode && selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Avatar(
                    name = displayName,
                    color = Color(0xFF4A90D9),
                    size = 36.dp,
                    avatarResName = post.identityAvatarResName,
                    customAvatarUri = post.identityCustomAvatarUri
                )
                Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(text = time, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TopicText(
                        text = body,
                        onTopicClick = if (removalMode) { { onToggleSelection() } } else onTopicClick,
                        onClick = rowClick,
                        onLongClick = rowLongClick,
                        style = TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.count_comments, post.commentCount),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        ListPostImageIndicator(imageUris = post.imageUris)
                        if (removalMode && selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.topics_post_selected_cd),
                                tint = WeiboOrange,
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
