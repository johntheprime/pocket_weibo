package com.pocketweibo.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.local.entity.PostEntity
import com.pocketweibo.data.local.entity.PostReminderEntity
import com.pocketweibo.data.repository.WeiboRepository
import com.pocketweibo.diagnostic.DiagnosticLog
import com.pocketweibo.reminder.ReminderRepeatRule
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

/**
 * Returns the cached comments only when they were loaded for [requestedPostId]; otherwise
 * `null` (loading) so a stale empty/non-empty list from the previously opened post is never
 * rendered on the first frame after switching posts.
 */
internal fun commentsForRequestedPost(
    requestedPostId: Long,
    loadedPostId: Long?,
    comments: List<CommentWithIdentity>?
): List<CommentWithIdentity>? =
    if (loadedPostId == requestedPostId) comments else null

class PostDetailViewModel(private val repository: WeiboRepository) : ViewModel() {

    private var activePostId: Long = 0L
    private var postRefreshJob: Job? = null
    private var commentsJob: Job? = null
    private var remindersJob: Job? = null

    private val _post = MutableStateFlow<PostWithIdentity?>(null)
    val post: StateFlow<PostWithIdentity?> = _post.asStateFlow()
    
    /**
     * F-122: `null` means comments for the active post have not been loaded yet (or are being
     * switched); an empty list is a real "no comments" result. This keeps the UI from treating
     * the pre-emission default as an empty comments state and flashing the blank comments card.
     */
    private val _comments = MutableStateFlow<List<CommentWithIdentity>?>(null)
    val comments: StateFlow<List<CommentWithIdentity>?> = _comments.asStateFlow()

    /**
     * Post id the current `_comments` value belongs to. The UI drops cached rows whose id does
     * not match the requested post, because the Activity-scoped ViewModel can still hold the
     * previous post's state on the first composition frame before `loadPost(newId)` runs.
     */
    private val _commentsPostId = MutableStateFlow<Long?>(null)
    val commentsPostId: StateFlow<Long?> = _commentsPostId.asStateFlow()

    private val _reminders = MutableStateFlow<List<PostReminderEntity>>(emptyList())
    val reminders: StateFlow<List<PostReminderEntity>> = _reminders.asStateFlow()

    /** Last reminder firing for this post; makes reminder-driven TODOs visible in detail. */
    private val _todoLastFiredAt = MutableStateFlow<Long?>(null)
    val todoLastFiredAt: StateFlow<Long?> = _todoLastFiredAt.asStateFlow()

    private var todoFiringJob: Job? = null

    fun loadPost(postId: Long) {
        val switchingPost = activePostId != 0L && activePostId != postId
        activePostId = postId
        postRefreshJob?.cancel()
        commentsJob?.cancel()
        remindersJob?.cancel()
        todoFiringJob?.cancel()
        _reminders.value = emptyList()
        _todoLastFiredAt.value = null
        if (switchingPost) {
            // Drop the previous post's cached rows so they never flash under the new post;
            // reloading the same post keeps its loaded rows visible while the flow refreshes.
            _post.value = null
            _comments.value = null
            _commentsPostId.value = null
        }
        todoFiringJob = viewModelScope.launch {
            repository.observeLastReminderFirings().collect { firings ->
                if (activePostId == postId) {
                    _todoLastFiredAt.value = firings.firstOrNull { it.postId == postId }?.lastFiredAtMillis
                }
            }
        }
        postRefreshJob = viewModelScope.launch {
            repository.allPosts.collect { posts ->
                if (activePostId == postId) {
                    _post.value = posts.find { it.id == postId }
                }
            }
        }
        commentsJob = viewModelScope.launch {
            repository.getCommentsByPost(postId).collect { commentList ->
                if (activePostId == postId) {
                    _comments.value = commentList
                    _commentsPostId.value = postId
                }
            }
        }
        remindersJob = viewModelScope.launch {
            repository.observePostReminders().collect { all ->
                if (activePostId == postId) {
                    _reminders.value = all.filter { it.postId == postId }
                }
            }
        }
    }
    
    fun addComment(content: String, preparedVoice: File? = null) {
        val currentPost = _post.value ?: return
        viewModelScope.launch {
            val identity = repository.activeIdentity.first() ?: return@launch
            repository.insertCommentWithOptionalVoice(
                postId = currentPost.id,
                identityId = identity.id,
                text = content,
                preparedVoice = preparedVoice,
            )
        }
    }

    override fun onCleared() {
        postRefreshJob?.cancel()
        commentsJob?.cancel()
        remindersJob?.cancel()
        todoFiringJob?.cancel()
        super.onCleared()
    }

    fun deletePost(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val entity: PostEntity = repository.getPostEntityById(activePostId) ?: return@launch
            repository.deletePost(entity)
            onDeleted()
        }
    }

    fun togglePin() {
        viewModelScope.launch {
            repository.togglePostPin(activePostId)
        }
    }

    fun setTodoDone(done: Boolean) {
        viewModelScope.launch {
            repository.setTodoDoneAt(activePostId, if (done) System.currentTimeMillis() else null)
        }
    }

    /** F-069: hide/unhide a comment; hidden ones fold to the bottom of the comment list until restored. */
    fun setCommentHidden(commentId: Long, hidden: Boolean) {
        viewModelScope.launch {
            repository.setCommentHidden(commentId, hidden)
        }
    }

    fun scheduleReminderAt(fireAtMillis: Long, repeatRule: String = ReminderRepeatRule.NONE) {
        val p = _post.value ?: return
        viewModelScope.launch {
            DiagnosticLog.d(
                "PW_Reminder",
                "UI schedule postId=${p.id} fireAtMillis=$fireAtMillis repeat=$repeatRule"
            )
            repository.schedulePostReminder(p.id, fireAtMillis, repeatRule)
        }
    }

    class Factory(private val repository: WeiboRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PostDetailViewModel(repository) as T
        }
    }
}
