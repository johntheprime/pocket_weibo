package com.pocketweibo.ui.screens.topics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.repository.WeiboRepository
import com.pocketweibo.ui.util.extractTopicTags
import com.pocketweibo.ui.util.isReservedTopicKey
import com.pocketweibo.ui.util.isTodoMarked
import com.pocketweibo.ui.util.resolveTopicKey
import com.pocketweibo.ui.util.stableTopicDisplayName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** A topic derived from hashtags. `key` is stable across capitalization changes. */
data class TopicItem(
    val key: String,
    val displayName: String,
    val postCount: Int,
    val firstAt: Long,
    val lastAt: Long,
    val identityCount: Int,
    /** Every hashtag key folded into this topic, including manual merge sources. */
    val sourceKeys: Set<String> = emptySet()
)

enum class TodoReason { MARKER, REMINDER, BOTH }

/** An unfinished TODO post and why it qualified for the list. */
data class TodoItem(
    val post: PostWithIdentity,
    val reason: TodoReason,
    val lastFiredAt: Long?
)

private class TopicAccumulator(
    val key: String,
    var firstAt: Long,
    var lastAt: Long,
    val identityIds: MutableSet<Long>
) {
    var postCount: Int = 1
    val displayNames = mutableListOf<String>()

    /** Spellings written exactly as [key]; a merge target keeps this name. */
    val ownDisplayNames = mutableListOf<String>()
    val sourceKeys = mutableSetOf(key)

    fun toTopicItem(): TopicItem {
        // Merging A into B must make A disappear and leave B in the list, so a topic that
        // absorbed merges keeps its own spelling. Only fall back to the most frequent
        // spelling when the target itself has never been written in posts.
        val absorbedMerge = sourceKeys.any { it != key }
        val names = if (absorbedMerge && ownDisplayNames.isNotEmpty()) ownDisplayNames else displayNames
        return TopicItem(
            key = key,
            displayName = stableTopicDisplayName(names),
            postCount = postCount,
            firstAt = firstAt,
            lastAt = lastAt,
            identityCount = identityIds.size,
            sourceKeys = sourceKeys.toSet()
        )
    }
}

/**
 * Folds hashtag spellings into topics. Merge aliases decide which topic a spelling belongs to,
 * so a merged source key never shows up as a topic of its own.
 */
internal fun deriveTopics(
    posts: List<PostWithIdentity>,
    aliases: Map<String, String>,
    exclusions: Set<Pair<String, Long>>
): List<TopicItem> {
    val grouped = LinkedHashMap<String, TopicAccumulator>()
    for (post in posts) {
        // Resolve aliases before de-duplicating so `#AI #ai` counts once after a merge.
        val resolvedTags = extractTopicTags(post.content)
            .map { it to resolveTopicKey(it.key, aliases) }
        for ((tag, key) in resolvedTags.distinctBy { it.second }) {
            if (isReservedTopicKey(tag.key)) continue
            if ((key to post.id) in exclusions) continue
            val current = grouped[key]
            if (current == null) {
                grouped[key] = TopicAccumulator(
                    key = key,
                    firstAt = post.createdAt,
                    lastAt = post.createdAt,
                    identityIds = mutableSetOf(post.identityId ?: -1L)
                ).also {
                    it.displayNames.add(tag.displayName)
                    it.sourceKeys.add(tag.key)
                }
            } else {
                current.postCount += 1
                current.displayNames.add(tag.displayName)
                current.sourceKeys.add(tag.key)
                current.firstAt = minOf(current.firstAt, post.createdAt)
                current.lastAt = maxOf(current.lastAt, post.createdAt)
                current.identityIds.add(post.identityId ?: -1L)
            }
            // The target spelling is often de-duplicated away above, but it still names the topic.
            resolvedTags.firstOrNull { it.first.key == key }?.let { (own, _) ->
                grouped.getValue(key).ownDisplayNames.add(own.displayName)
            }
        }
    }
    return grouped.values.map { it.toTopicItem() }.sortedWith(
        compareByDescending<TopicItem> { it.lastAt }
            .thenByDescending { it.postCount }
            .thenBy { it.displayName }
    )
}

private data class TopicSnapshot(
    val posts: List<PostWithIdentity>,
    val aliases: Map<String, String>,
    val exclusions: Set<Pair<String, Long>>
)

class TopicsViewModel(private val repository: WeiboRepository) : ViewModel() {

    private val _topics = MutableStateFlow<List<TopicItem>>(emptyList())
    val topics: StateFlow<List<TopicItem>> = _topics.asStateFlow()

    private val _allPosts = MutableStateFlow<List<PostWithIdentity>>(emptyList())
    val allPosts: StateFlow<List<PostWithIdentity>> = _allPosts.asStateFlow()

    /** Manual topic merges: lowercase source key → lowercase target key. */
    private val _topicAliases = MutableStateFlow<Map<String, String>>(emptyMap())
    val topicAliases: StateFlow<Map<String, String>> = _topicAliases.asStateFlow()

    /** Posts manually removed from a canonical topic. */
    private val _topicExclusions = MutableStateFlow<Set<Pair<String, Long>>>(emptySet())
    val topicExclusions: StateFlow<Set<Pair<String, Long>>> = _topicExclusions.asStateFlow()

    private val _lastFirings = MutableStateFlow<Map<Long, Long>>(emptyMap())
    private val _unfinishedTodos = MutableStateFlow<List<TodoItem>>(emptyList())
    val unfinishedTodos: StateFlow<List<TodoItem>> = _unfinishedTodos.asStateFlow()

    private val _completedTodos = MutableStateFlow<List<PostWithIdentity>>(emptyList())
    val completedTodos: StateFlow<List<PostWithIdentity>> = _completedTodos.asStateFlow()

    init {
        observeTopics()
        observeReminderFirings()
        observeTodos()
    }

    private fun observeTopics() {
        viewModelScope.launch {
            combine(
                repository.allPosts,
                repository.topicAliases,
                repository.topicExclusions
            ) { posts, aliasRows, exclusionRows ->
                TopicSnapshot(
                    posts = posts,
                    aliases = aliasRows.associate { it.fromKey to it.toKey },
                    exclusions = exclusionRows.map { it.topicKey to it.postId }.toSet()
                )
            }.collect { snapshot ->
                _allPosts.value = snapshot.posts
                _topicAliases.value = snapshot.aliases
                _topicExclusions.value = snapshot.exclusions
                _topics.value = deriveTopics(snapshot.posts, snapshot.aliases, snapshot.exclusions)
            }
        }
    }

    private fun observeReminderFirings() {
        viewModelScope.launch {
            repository.observeLastReminderFirings().collect { rows ->
                _lastFirings.value = rows.associate { it.postId to it.lastFiredAtMillis }
            }
        }
    }

    private fun observeTodos() {
        viewModelScope.launch {
            combine(_allPosts, _lastFirings) { posts, firings ->
                val unfinished = mutableListOf<TodoItem>()
                val completed = mutableListOf<PostWithIdentity>()
                for (post in posts) {
                    if (post.todoDoneAt != null) {
                        completed.add(post)
                        continue
                    }
                    val marked = isTodoMarked(post.content)
                    val firedAt = firings[post.id]
                    if (marked || firedAt != null) {
                        val reason = when {
                            marked && firedAt != null -> TodoReason.BOTH
                            marked -> TodoReason.MARKER
                            else -> TodoReason.REMINDER
                        }
                        unfinished.add(TodoItem(post, reason, firedAt))
                    }
                }
                unfinished.sortWith(
                    compareByDescending<TodoItem> { it.lastFiredAt ?: it.post.createdAt }
                        .thenByDescending { it.post.createdAt }
                )
                completed.sortByDescending { it.todoDoneAt ?: 0L }
                unfinished to completed
            }.collect { (unfinished, completed) ->
                _unfinishedTodos.value = unfinished
                _completedTodos.value = completed
            }
        }
    }

    fun markTodoDone(postId: Long) {
        viewModelScope.launch {
            repository.setTodoDoneAt(postId, System.currentTimeMillis())
        }
    }

    fun reopenTodo(postId: Long) {
        viewModelScope.launch {
            repository.setTodoDoneAt(postId, null)
        }
    }

    /** Merges every selected topic into [toKey] in one batch. */
    fun mergeTopics(fromKeys: List<String>, toKey: String) {
        viewModelScope.launch {
            for (fromKey in fromKeys) repository.mergeTopics(fromKey, toKey)
        }
    }

    /** Splits merged spellings that resolve to any of [canonicalKeys] back out. */
    fun unmergeTopicAliases(canonicalKeys: List<String>) {
        viewModelScope.launch {
            for (key in canonicalKeys) repository.unmergeTopicAliases(key)
        }
    }

    /** Removes several posts from the same topic in one batch. */
    fun excludePostsFromTopic(topicKey: String, postIds: List<Long>) {
        viewModelScope.launch {
            for (postId in postIds) repository.excludePostFromTopic(topicKey, postId)
        }
    }

    fun restoreExcludedPosts(topicKeys: List<String>) {
        viewModelScope.launch {
            for (key in topicKeys) repository.restoreExcludedPosts(key)
        }
    }

    class Factory(private val repository: WeiboRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TopicsViewModel(repository) as T
        }
    }
}
