package com.pocketweibo.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.local.entity.PostReminderEntity
import com.pocketweibo.data.prefs.CommentCtaStyle
import com.pocketweibo.ui.components.commentReplyIds
import com.pocketweibo.ui.theme.PocketTheme

@Composable
internal fun PostDetailBodyList(
    post: PostWithIdentity?,
    reminders: List<PostReminderEntity>,
    todoLastFiredAt: Long?,
    /** F-122: null while comments are still loading; empty list is a real empty state. */
    comments: List<CommentWithIdentity>?,
    visibleComments: List<CommentWithIdentity>,
    hiddenComments: List<CommentWithIdentity>,
    hiddenCommentsExpanded: Boolean,
    detailListState: LazyListState,
    contentPadding: PaddingValues,
    onTopicClick: (String) -> Unit,
    onShareClick: (PostWithIdentity) -> Unit,
    onImageClick: (Int, PostWithIdentity) -> Unit,
    onCopyPost: (PostWithIdentity) -> Unit,
    onCopyAllComments: () -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    onPrint: () -> Unit,
    onDeletePost: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleTodoDone: (PostWithIdentity) -> Unit,
    onScheduleReminderAt: (Long, String, String?) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenAppDetailsSettings: () -> Unit,
    onOpenPendingReminders: (Long?) -> Unit,
    onCancelReminder: (Long) -> Unit,
    onWriteFirstComment: () -> Unit,
    onReplyComment: (CommentWithIdentity) -> Unit,
    onHideComment: (CommentWithIdentity) -> Unit,
    onToggleHiddenExpanded: () -> Unit,
    onRestoreComment: (Long) -> Unit
) {
    val hideEmptyCommentsSection =
        PocketTheme.style.postDetail.commentCtaStyle == CommentCtaStyle.HIDDEN
    val replyCommentIds = remember(comments) { commentReplyIds(comments.orEmpty()) }
    LazyColumn(
        state = detailListState,
        modifier = Modifier
            .fillMaxSize()
            .background(detailCanvasColor())
            // The bottom bar already reserves the IME/navigation-bar space via innerPadding;
            // adding imePadding() here doubled it and left a keyboard-height gap above the input.
            .padding(contentPadding)
    ) {
        post?.let { currentPost ->
            item(key = "post_card") {
                Column {
                    PostDetailCard(
                        post = currentPost,
                        onTopicClick = onTopicClick,
                        onShareClick = { onShareClick(currentPost) },
                        onPostImageClick = { index -> onImageClick(index, currentPost) },
                        onCopyPost = { onCopyPost(currentPost) },
                        commentCount = visibleComments.size,
                        onCopyAllComments = onCopyAllComments,
                        onExportPdf = onExportPdf,
                        onExportPng = onExportPng,
                        onPrint = onPrint,
                        onDeletePost = onDeletePost,
                        onTogglePin = onTogglePin,
                        todoLastFiredAt = todoLastFiredAt,
                        onToggleTodoDone = { onToggleTodoDone(currentPost) },
                        onScheduleReminderAt = onScheduleReminderAt,
                        onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                        onOpenAppDetailsSettings = onOpenAppDetailsSettings
                    )
                    if (reminders.isNotEmpty()) {
                        ReminderDetailsSection(
                            reminders = reminders,
                            onOpenPendingReminders = onOpenPendingReminders,
                            onCancelReminder = onCancelReminder
                        )
                    }
                }
            }

            // F-122: wait for the first comments emission (post + comments loaded) before
            // rendering the header/empty card or list, so opening a post never blinks the
            // blank/empty comments state before Room delivers the rows.
            comments?.let { loadedComments ->
                // F-131: HIDDEN CTA means the empty comments section is fully invisible: no
                // divider, no header and no "no comments yet" hint — only the docked composer.
                val showCommentsSection =
                    loadedComments.isNotEmpty() || !hideEmptyCommentsSection
                if (showCommentsSection) {
                    item(key = "comments_section_divider") {
                        CommentsSectionDivider()
                    }
                    // No section label when there are no comments: the empty card already names
                    // the section and carries the single chat-bubble symbol.
                    if (loadedComments.isNotEmpty()) {
                        item(key = "comments_header") {
                            CommentsHeader(
                                visibleCommentCount = visibleComments.size,
                                hiddenCommentCount = hiddenComments.size
                            )
                        }
                        items(visibleComments, key = { "comment_${it.id}" }) { comment ->
                            CommentCard(
                                comment = comment,
                                replyCommentIds = replyCommentIds,
                                onHideClick = { onHideComment(comment) },
                                onReplyClick = { onReplyComment(comment) }
                            )
                        }
                        if (hiddenComments.isNotEmpty()) {
                            item(key = "hidden_comments_fold") {
                                HiddenCommentsFold(
                                    hiddenComments = hiddenComments,
                                    replyCommentIds = replyCommentIds,
                                    expanded = hiddenCommentsExpanded,
                                    onToggleExpanded = onToggleHiddenExpanded,
                                    onRestore = onRestoreComment
                                )
                            }
                        }
                    } else {
                        item(key = "comments_empty") {
                            CommentsEmptyState(onWriteFirst = onWriteFirstComment)
                        }
                    }
                }
            }

            item(key = "detail_bottom_space") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
