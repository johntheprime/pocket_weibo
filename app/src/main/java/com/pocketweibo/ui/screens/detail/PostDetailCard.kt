package com.pocketweibo.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.data.prefs.IconTextMode
import com.pocketweibo.data.prefs.PostDetailMenuPosition
import com.pocketweibo.data.prefs.RemindActionPosition
import com.pocketweibo.ui.components.Avatar
import com.pocketweibo.ui.components.PocketDropdownMenu
import com.pocketweibo.ui.components.PocketMenuItem
import com.pocketweibo.ui.components.PocketMenuDivider
import com.pocketweibo.ui.components.PostImageGallery
import com.pocketweibo.ui.components.SelectablePostBody
import com.pocketweibo.ui.util.RelativeTimePreset
import com.pocketweibo.ui.util.identityDisplayName
import com.pocketweibo.ui.reminder.ReminderPickerDialog
import com.pocketweibo.ui.theme.PocketTheme
import com.pocketweibo.ui.theme.postTextStyle
import com.pocketweibo.ui.util.formatExactTime
import com.pocketweibo.ui.util.formatExportPostTime
import com.pocketweibo.ui.util.formatRelativeTime
import com.pocketweibo.ui.util.isTodoMarked

private const val COMMENT_VOICE_MAX_RECORD_MS = 120_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PostDetailCard(
    post: PostWithIdentity,
    onTopicClick: (String) -> Unit,
    onShareClick: () -> Unit,
    onPostImageClick: (Int) -> Unit,
    onCopyPost: () -> Unit,
    commentCount: Int,
    onCopyAllComments: () -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    onPrint: () -> Unit,
    onDeletePost: () -> Unit,
    onTogglePin: () -> Unit,
    todoLastFiredAt: Long?,
    onToggleTodoDone: () -> Unit,
    onScheduleReminderAt: (Long, String, String?) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenAppDetailsSettings: () -> Unit
) {
    val resources = LocalContext.current.resources
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val shareLabel = stringResource(R.string.post_detail_action_share)
    val remindLabel = stringResource(R.string.post_detail_action_remind)
    val detailStyle = PocketTheme.style.postDetail
    val shareCd = stringResource(R.string.post_detail_share_cd)
    val displayName = identityDisplayName(post.identityName)
    val relativeTime = remember(post.createdAt) {
        resources.formatRelativeTime(post.createdAt, RelativeTimePreset.PostDetail)
    }
    val editorialTime = remember(post.createdAt) {
        resources.formatExportPostTime(post.createdAt, ExportTimeFormat.FULL)
    }
    val exactTime = remember(post.createdAt) { resources.formatExactTime(post.createdAt) }
    val timeMeta = if (relativeTime != exactTime) "$relativeTime · $editorialTime" else editorialTime
    var moreExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRemindPicker by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 10.dp)
            .detailCard(RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            val menuAtBottom = detailStyle.menuPosition == PostDetailMenuPosition.BOTTOM_RIGHT
            val hasHeader = detailStyle.showAvatar || detailStyle.showAuthor ||
                detailStyle.showTimestamp || !menuAtBottom
            val moreMenu: @Composable () -> Unit = {
                PostMoreMenu(
                    post = post,
                    commentCount = commentCount,
                    menuStyle = detailStyle.menuStyle,
                    expanded = moreExpanded,
                    onExpandedChange = { moreExpanded = it },
                    onDeleteRequested = { showDeleteConfirm = true },
                    onCopyPost = onCopyPost,
                    onCopyAllComments = onCopyAllComments,
                    onScheduleReminder = { showRemindPicker = true },
                    onExportPdf = onExportPdf,
                    onExportPng = onExportPng,
                    onPrint = onPrint,
                    onTogglePin = onTogglePin,
                )
            }
            if (hasHeader) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (detailStyle.showAvatar) {
                        Avatar(
                            name = displayName,
                            color = PocketTheme.colors.avatarDefault,
                            size = 48.dp,
                            avatarResName = post.identityAvatarResName,
                            customAvatarUri = post.identityCustomAvatarUri
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = if (detailStyle.showAvatar) 12.dp else 0.dp)
                    ) {
                        if (detailStyle.showAuthor) {
                            Text(
                                text = displayName,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (detailStyle.showTimestamp) {
                            Text(
                                text = timeMeta,
                                fontSize = 12.sp,
                                color = secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    top = if (detailStyle.showAuthor) 3.dp else 0.dp
                                )
                            )
                        }
                    }
                    if (!menuAtBottom) moreMenu()
                }
            }

            val todoRelevant = post.todoDoneAt != null ||
                isTodoMarked(post.content) ||
                todoLastFiredAt != null
            if (todoRelevant) {
                PostTodoStatus(
                    doneAt = post.todoDoneAt,
                    lastFiredAt = todoLastFiredAt,
                    onToggleDone = onToggleTodoDone,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            SelectablePostBody(
                text = post.content,
                onTopicClick = onTopicClick,
                style = postTextStyle(
                    TextStyle(
                        fontSize = 17.sp,
                        color = primaryText,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Normal
                    )
                ),
                modifier = Modifier.padding(top = 14.dp)
            )

            if (PostAttachmentStorage.parseStoredPaths(post.imageUris).isNotEmpty()) {
                PostImageGallery(
                    imageUris = post.imageUris,
                    maxHeight = 160.dp,
                    modifier = Modifier.padding(top = 14.dp),
                    enableImageClick = true,
                    onImageClick = onPostImageClick,
                    imageContentDescription = stringResource(R.string.post_image_detail_cd)
                )
            }

            if (detailStyle.showRemindAction || detailStyle.showShareAction) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(
                        space = 8.dp,
                        alignment = if (detailStyle.remindActionPosition == RemindActionPosition.TRAILING) {
                            Alignment.End
                        } else {
                            Alignment.Start
                        }
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val remindFirst = detailStyle.remindActionPosition != RemindActionPosition.TRAILING
                    if (detailStyle.showRemindAction && remindFirst) {
                        PostActionPill(
                            icon = Icons.Default.Alarm,
                            label = remindLabel,
                            contentDescription = remindLabel,
                            highlighted = true,
                            mode = detailStyle.actionButtonStyle,
                            onClick = { showRemindPicker = true }
                        )
                    }
                    if (detailStyle.showShareAction) {
                        PostActionPill(
                            icon = Icons.Default.Share,
                            label = shareLabel,
                            contentDescription = shareCd,
                            mode = detailStyle.actionButtonStyle,
                            onClick = onShareClick
                        )
                    }
                    if (detailStyle.showRemindAction && !remindFirst) {
                        PostActionPill(
                            icon = Icons.Default.Alarm,
                            label = remindLabel,
                            contentDescription = remindLabel,
                            highlighted = true,
                            mode = detailStyle.actionButtonStyle,
                            onClick = { showRemindPicker = true }
                        )
                    }
                }
            }

            if (menuAtBottom) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (detailStyle.showRemindAction || detailStyle.showShareAction) 10.dp else 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    moreMenu()
                }
            }

            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text(stringResource(R.string.post_detail_delete_confirm_title)) },
                    text = { Text(stringResource(R.string.post_detail_delete_confirm_body)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteConfirm = false
                                onDeletePost()
                            }
                        ) {
                            Text(stringResource(R.string.delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                )
            }
            if (showRemindPicker) {
                ReminderPickerDialog(
                    onDismissRequest = { showRemindPicker = false },
                    onScheduleAt = { fireAt, repeatRule ->
                        showRemindPicker = false
                        onScheduleReminderAt(fireAt, repeatRule, null)
                    },
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onOpenAppDetailsSettings = onOpenAppDetailsSettings,
                    titleText = stringResource(R.string.post_detail_remind_title),
                    additionalHint = null
                )
            }
        }
    }
}

/** F-132: shared overflow menu so it can sit at the top or bottom of the post card. */
@Composable
private fun PostMoreMenu(
    post: PostWithIdentity,
    commentCount: Int,
    menuStyle: IconTextMode,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onDeleteRequested: () -> Unit,
    onCopyPost: () -> Unit,
    onCopyAllComments: () -> Unit,
    onScheduleReminder: () -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    onPrint: () -> Unit,
    onTogglePin: () -> Unit,
) {
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val detailStyle = PocketTheme.style.postDetail
    val moreCd = stringResource(R.string.post_detail_more_cd)
    val compactMenu = menuStyle == IconTextMode.ICON_ONLY
    Box {
        IconButton(
            onClick = { onExpandedChange(true) },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = moreCd,
                tint = secondaryText,
                modifier = Modifier.size(22.dp)
            )
        }
        PocketDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            header = stringResource(R.string.post_detail_menu_header),
            minWidth = if (compactMenu) 48.dp else 200.dp,
            maxWidth = if (compactMenu) 360.dp else 280.dp,
            horizontal = compactMenu,
        ) {
            // Copy full text always stays in the menu so the section above the first divider
            // is never empty (which would leave a stray separator line at the top).
            PocketMenuItem(
                iconTextMode = menuStyle,
                text = stringResource(R.string.post_detail_menu_copy),
                icon = Icons.Default.ContentCopy,
                onClick = {
                    onExpandedChange(false)
                    onCopyPost()
                }
            )
            if (detailStyle.showMenuCopyAllComments && commentCount > 0) {
                PocketMenuItem(
                    iconTextMode = menuStyle,
                    text = stringResource(R.string.post_detail_menu_copy_post_comments),
                    icon = Icons.Default.Comment,
                    onClick = {
                        onExpandedChange(false)
                        onCopyAllComments()
                    }
                )
            }
            if (detailStyle.showMenuExportPdf) {
                PocketMenuItem(
                    iconTextMode = menuStyle,
                    text = stringResource(R.string.post_detail_menu_export_pdf),
                    icon = Icons.Default.PictureAsPdf,
                    onClick = {
                        onExpandedChange(false)
                        onExportPdf()
                    }
                )
            }
            if (detailStyle.showMenuExportPng) {
                PocketMenuItem(
                    iconTextMode = menuStyle,
                    text = stringResource(R.string.post_detail_menu_export_png),
                    icon = Icons.Default.Image,
                    onClick = {
                        onExpandedChange(false)
                        onExportPng()
                    }
                )
            }
            if (detailStyle.showMenuPrint) {
                PocketMenuItem(
                    iconTextMode = menuStyle,
                    text = stringResource(R.string.post_detail_menu_print),
                    icon = Icons.Default.Print,
                    onClick = {
                        onExpandedChange(false)
                        onPrint()
                    }
                )
            }
            PocketMenuDivider(vertical = compactMenu)
            PocketMenuItem(
                iconTextMode = menuStyle,
                text = stringResource(R.string.post_detail_menu_remind),
                icon = Icons.Default.Alarm,
                onClick = {
                    onExpandedChange(false)
                    onScheduleReminder()
                }
            )
            PocketMenuItem(
                iconTextMode = menuStyle,
                text = if (post.isPinned) stringResource(R.string.post_detail_menu_unpin)
                else stringResource(R.string.post_detail_menu_pin),
                icon = if (post.isPinned) Icons.Outlined.PushPin else Icons.Default.PushPin,
                onClick = {
                    onExpandedChange(false)
                    onTogglePin()
                }
            )
            PocketMenuDivider(vertical = compactMenu)
            PocketMenuItem(
                iconTextMode = menuStyle,
                text = stringResource(R.string.post_detail_menu_delete),
                icon = Icons.Default.DeleteOutline,
                destructive = true,
                onClick = {
                    onExpandedChange(false)
                    onDeleteRequested()
                }
            )
        }
    }
}

/** TODO status is part of the post itself, so it is visible from detail and can be toggled there. */
