package com.pocketweibo.ui.screens.topics

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketweibo.R
import com.pocketweibo.PocketWeiboApp
import com.pocketweibo.ui.components.WeiboTitleBar
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.util.resolveTopicKey

enum class TopicsSection { TOPICS, TODO }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun TopicsScreen(
    selectedTopicKey: String?,
    topicQuery: String,
    onTopicQueryChange: (String) -> Unit,
    section: TopicsSection,
    onSectionChange: (TopicsSection) -> Unit,
    showCompleted: Boolean,
    onToggleCompleted: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onCloseTopic: () -> Unit,
    onTopicClick: (String) -> Unit,
    onPostClick: (Long) -> Unit,
    onDiscussAgain: (key: String, name: String) -> Unit,
    onOpenManage: () -> Unit,
    topicListState: LazyListState,
    topicTimelineListState: LazyListState,
    todoListState: LazyListState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as PocketWeiboApp
    val viewModel: TopicsViewModel = viewModel(
        factory = TopicsViewModel.Factory(app.repository)
    )

    val topics by viewModel.topics.collectAsStateWithLifecycle()
    val allPosts by viewModel.allPosts.collectAsStateWithLifecycle()
    val unfinishedTodos by viewModel.unfinishedTodos.collectAsStateWithLifecycle()
    val completedTodos by viewModel.completedTodos.collectAsStateWithLifecycle()
    val topicAliases by viewModel.topicAliases.collectAsStateWithLifecycle()
    val topicExclusions by viewModel.topicExclusions.collectAsStateWithLifecycle()
    // Only the topic-detail menu opens a merge dialog; list cards use the central Manage screen.
    var mergeSource by remember { mutableStateOf<TopicItem?>(null) }
    var removalMode by remember { mutableStateOf(false) }
    var postsToRemove by remember { mutableStateOf(emptySet<Long>()) }
    LaunchedEffect(selectedTopicKey) {
        removalMode = false
        postsToRemove = emptySet()
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val selectedTopic = selectedTopicKey?.let { key ->
        val resolved = resolveTopicKey(key, topicAliases)
        topics.find { it.key == resolved }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PocketTheme.colors.background)
    ) {
        when {
            selectedTopic != null -> {
                val mergedSourceKeys = topicAliases
                    .filterValues { resolveTopicKey(it, topicAliases) == selectedTopic.key }
                    .keys
                    .sorted()
                val excludedPostIds = topicExclusions
                    .filter { it.first == selectedTopic.key }
                    .map { it.second }
                    .toSet()
                WeiboTitleBar(
                    title = "#${selectedTopic.displayName}",
                    leftIcon = {
                        IconButton(onClick = onCloseTopic) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = stringResource(R.string.back_cd),
                                tint = PocketTheme.colors.textPrimary
                            )
                        }
                    },
                    rightIcon = {
                        TopicDetailMenu(
                            mergedCount = mergedSourceKeys.size,
                            excludedCount = excludedPostIds.size,
                            onMerge = { mergeSource = selectedTopic },
                            onUnmerge = { viewModel.unmergeTopicAliases(listOf(selectedTopic.key)) },
                            onRestoreExcluded = {
                                viewModel.restoreExcludedPosts(listOf(selectedTopic.key))
                            },
                            onEnterRemoveMode = {
                                postsToRemove = emptySet()
                                removalMode = true
                            }
                        )
                    }
                )
                if (removalMode) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = PocketTheme.colors.accentSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.topics_remove_mode_hint),
                                fontSize = 12.sp,
                                color = PocketTheme.colors.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = stringResource(
                                    R.string.topics_remove_mode_selected,
                                    postsToRemove.size
                                ),
                                fontSize = 12.sp,
                                color = PocketTheme.colors.textSecondary
                            )
                            TextButton(onClick = {
                                removalMode = false
                                postsToRemove = emptySet()
                            }) {
                                Text(stringResource(R.string.cancel), fontSize = 12.sp)
                            }
                            TextButton(
                                enabled = postsToRemove.isNotEmpty(),
                                onClick = {
                                    viewModel.excludePostsFromTopic(
                                        selectedTopic.key,
                                        postsToRemove.toList()
                                    )
                                    removalMode = false
                                    postsToRemove = emptySet()
                                }
                            ) {
                                Text(
                                    stringResource(R.string.topics_remove_mode_confirm),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                TopicDetailContent(
                    topic = selectedTopic,
                    posts = allPosts,
                    aliases = topicAliases,
                    excludedPostIds = excludedPostIds,
                    mergedSourceKeys = mergedSourceKeys,
                    listState = topicTimelineListState,
                    removalMode = removalMode,
                    selectedPostIds = postsToRemove,
                    onTopicClick = onTopicClick,
                    onPostClick = onPostClick,
                    onTogglePostSelection = { postId ->
                        postsToRemove = if (postId in postsToRemove) {
                            postsToRemove - postId
                        } else {
                            postsToRemove + postId
                        }
                    },
                    onDiscussAgain = { onDiscussAgain(selectedTopic.key, selectedTopic.displayName) }
                )
            }

            else -> {
                TopicsHeader(
                    section = section,
                    topicCount = topics.size,
                    todoCount = unfinishedTodos.size,
                    onSectionChange = onSectionChange
                )
                if (section == TopicsSection.TOPICS) {
                    val searchColors = PocketTheme.colors
                    OutlinedTextField(
                        value = topicQuery,
                        onValueChange = onTopicQueryChange,
                        placeholder = {
                            Text(
                                stringResource(R.string.topics_search_hint),
                                color = searchColors.textTertiary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = searchColors.textSecondary
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onOpenManage,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = stringResource(R.string.topics_manage),
                                        tint = searchColors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (topicQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onTopicQueryChange("") },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = stringResource(R.string.discover_clear_search_cd),
                                            tint = searchColors.textSecondary
                                        )
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = searchColors.card,
                            unfocusedContainerColor = searchColors.card,
                            focusedBorderColor = searchColors.accent,
                            unfocusedBorderColor = searchColors.outline,
                            cursorColor = searchColors.accent,
                            focusedTextColor = searchColors.textPrimary,
                            unfocusedTextColor = searchColors.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        })
                    )
                    TopicListContent(
                        topics = topics,
                        query = topicQuery,
                        listState = topicListState,
                        onTopicClick = { topic -> onOpenTopic(topic.key) }
                    )
                } else {
                    TodoListContent(
                        unfinished = unfinishedTodos,
                        completed = completedTodos,
                        showCompleted = showCompleted,
                        onToggleCompleted = onToggleCompleted,
                        listState = todoListState,
                        onTopicClick = onTopicClick,
                        onPostClick = onPostClick,
                        onMarkDone = viewModel::markTodoDone,
                        onReopen = viewModel::reopenTodo
                    )
                }
            }
        }
    }

    mergeSource?.let { source ->
        MergeTopicDialog(
            sources = listOf(source),
            topics = topics,
            onDismiss = { mergeSource = null },
            onMerge = { target ->
                viewModel.mergeTopics(listOf(source.key), target.key)
                mergeSource = null
                onOpenTopic(target.key)
            }
        )
    }
}
