package com.pocketweibo.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.repository.WeiboRepository
import com.pocketweibo.ui.util.orderCommentsAsThread
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

class HomeViewModel(private val repository: WeiboRepository) : ViewModel() {

    private var commentsCollectJob: Job? = null
    
    private val _selectedPostId = MutableStateFlow<Long?>(null)
    val selectedPostId: StateFlow<Long?> = _selectedPostId.asStateFlow()
    
    /**
     * `null` means comments for the selected post have not been loaded yet (or are being
     * switched); an empty list is a real "no comments" result. This keeps the comment sheet
     * from flashing the empty state before Room delivers the rows (same sentinel as detail).
     */
    private val _comments = MutableStateFlow<List<CommentWithIdentity>?>(null)
    val comments: StateFlow<List<CommentWithIdentity>?> = _comments.asStateFlow()
    
    private val _showCommentSheet = MutableStateFlow(false)
    val showCommentSheet: StateFlow<Boolean> = _showCommentSheet.asStateFlow()
    
    fun openComments(postId: Long) {
        commentsCollectJob?.cancel()
        _selectedPostId.value = postId
        // Reset before the sheet composes so neither the previous post's comments nor the
        // empty-comments card can appear while the new query is still loading.
        _comments.value = null
        commentsCollectJob = viewModelScope.launch {
            repository.getCommentsByPost(postId).collect { commentList ->
                // Ignore a late emission from a cancelled/open-previous-post collector.
                if (_selectedPostId.value == postId) {
                    // The post-card comment sheet has no hidden-comment fold/restore affordance,
                    // unlike the detail screen, so hidden rows must never reach it.
                    _comments.value = orderCommentsAsThread(commentList.filter { it.hiddenAt == 0L })
                }
            }
        }
        _showCommentSheet.value = true
    }
    
    fun closeComments() {
        commentsCollectJob?.cancel()
        commentsCollectJob = null
        _showCommentSheet.value = false
        _selectedPostId.value = null
        _comments.value = null
    }
    
    fun addComment(
        postId: Long,
        content: String,
        preparedVoice: File? = null,
        replyingToCommentId: Long? = null
    ) {
        viewModelScope.launch {
            val identity = repository.activeOrAnonymousIdentity() ?: return@launch
            repository.insertCommentWithOptionalVoice(
                postId = postId,
                identityId = identity.id,
                text = content,
                preparedVoice = preparedVoice,
                replyingToCommentId = replyingToCommentId,
            )
        }
    }
    
    fun deleteComment(commentId: Long) {
        viewModelScope.launch {
            repository.deleteComment(commentId)
        }
    }
    
    class Factory(private val repository: WeiboRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
