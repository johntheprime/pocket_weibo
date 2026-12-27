package com.pocketweibo.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketweibo.R
import com.pocketweibo.data.prefs.IconTextMode
import com.pocketweibo.data.local.entity.PostReminderEntity
import com.pocketweibo.reminder.ReminderRepeatRule
import com.pocketweibo.ui.util.formatReminderFireAt
import com.pocketweibo.ui.util.reminderUpcomingNeedsYear
import com.pocketweibo.ui.util.reminderRepeatShortLabel
import com.pocketweibo.ui.theme.GrayMiddle
import com.pocketweibo.ui.theme.TodoDone
import com.pocketweibo.ui.theme.TodoPending
import com.pocketweibo.ui.theme.WeiboOrange
import com.pocketweibo.ui.util.formatExactTime

private const val COMMENT_VOICE_MAX_RECORD_MS = 120_000L

@Composable
internal fun PostTodoStatus(
    doneAt: Long?,
    lastFiredAt: Long?,
    onToggleDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    val done = doneAt != null
    val accent = if (done) TodoDone else TodoPending
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (done) Icons.Default.Check else Icons.Default.Schedule,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            ) {
                Text(
                    text = stringResource(
                        if (done) R.string.post_detail_todo_done_title
                        else R.string.post_detail_todo_pending_title
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                if (doneAt != null) {
                    Text(
                        text = stringResource(
                            R.string.post_detail_todo_done_at,
                            resources.formatExactTime(doneAt)
                        ),
                        fontSize = 11.sp,
                        color = GrayMiddle,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                } else if (lastFiredAt != null) {
                    Text(
                        text = stringResource(
                            R.string.post_detail_todo_reminder_fired,
                            resources.formatExactTime(lastFiredAt)
                        ),
                        fontSize = 11.sp,
                        color = GrayMiddle,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            TextButton(onClick = onToggleDone) {
                Text(
                    text = stringResource(
                        if (done) R.string.post_detail_todo_reopen
                        else R.string.post_detail_todo_mark_done
                    ),
                    fontSize = 12.sp,
                    color = accent
                )
            }
        }
    }
}

/** Pending reminders for the open post; hidden entirely when the post has none. */
@Composable
internal fun ReminderDetailsSection(
    reminders: List<PostReminderEntity>,
    onOpenPendingReminders: (Long?) -> Unit,
    onCancelReminder: (Long) -> Unit
) {
    val res = LocalContext.current.resources
    val primaryText = MaterialTheme.colorScheme.onSurface
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp)
            .detailCard(
                shape = RoundedCornerShape(16.dp),
                outline = WeiboOrange.copy(alpha = 0.22f)
            )
            .semantics { contentDescription = res.getString(R.string.post_detail_reminder_section_cd) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenPendingReminders(null) }
                    .padding(vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = WeiboOrange,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.post_detail_reminder_section_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryText,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .weight(1f)
                )
                Text(
                    text = "(${reminders.size})",
                    fontSize = 12.sp,
                    color = secondaryText
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .size(18.dp)
                )
            }
            reminders.forEach { reminder ->
                val fireText = res.formatReminderFireAt(reminder.fireAtMillis)
                val repeatText = res.reminderRepeatShortLabel(reminder.repeatRule)
                val upcomingText = if (repeatText != null) {
                    val upcoming = ReminderRepeatRule.nextOccurrencesAfter(
                        reminder.fireAtMillis,
                        reminder.repeatRule,
                        count = 2
                    )
                    if (upcoming.size == 2) {
                        val includeYear = reminderUpcomingNeedsYear(
                            upcoming,
                            System.currentTimeMillis()
                        )
                        stringResource(
                            R.string.post_detail_reminder_row_upcoming,
                            res.formatReminderFireAt(upcoming[0], includeYear),
                            res.formatReminderFireAt(upcoming[1], includeYear)
                        )
                    } else {
                        null
                    }
                } else {
                    null
                }
                Divider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(start = 24.dp, top = 4.dp)
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenPendingReminders(reminder.id) }
                            .heightIn(min = 44.dp)
                            .padding(start = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (repeatText != null) {
                                stringResource(R.string.post_detail_reminder_row_repeat, fireText, repeatText)
                            } else {
                                stringResource(R.string.post_detail_reminder_row_once, fireText)
                            },
                            fontSize = 13.sp,
                            color = WeiboOrange,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onCancelReminder(reminder.id) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.post_detail_reminder_cancel_cd),
                                tint = secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (upcomingText != null) {
                        Text(
                            text = upcomingText,
                            fontSize = 11.5.sp,
                            color = secondaryText,
                            modifier = Modifier.padding(
                                start = 24.dp,
                                end = 16.dp,
                                bottom = 6.dp
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PostActionPill(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    mode: IconTextMode = IconTextMode.ICON_AND_TEXT,
) {
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
    val shape = RoundedCornerShape(50)
    val showIcon = mode != IconTextMode.TEXT_ONLY
    val showText = mode != IconTextMode.ICON_ONLY
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                if (highlighted) WeiboOrange.copy(alpha = 0.10f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
            )
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = if (showText) 12.dp else 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcon) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) WeiboOrange else secondaryText,
                modifier = Modifier.size(17.dp)
            )
        }
        if (showIcon && showText) Spacer(modifier = Modifier.width(6.dp))
        if (showText) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (highlighted) WeiboOrange else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
