package com.pocketweibo.data.repository

import android.content.Context
import com.pocketweibo.R
import com.pocketweibo.diagnostic.DiagnosticLog
import com.pocketweibo.data.local.dao.IdentityDao
import com.pocketweibo.data.local.dao.LastReminderFiring
import com.pocketweibo.data.local.dao.PostDao
import com.pocketweibo.data.local.dao.PostReminderDao
import com.pocketweibo.data.local.dao.PostReminderFiringDao
import com.pocketweibo.data.local.dao.PostReminderWithPreview
import com.pocketweibo.data.local.entity.PostReminderEntity
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.reminder.PostReminderAlarmScheduler
import com.pocketweibo.reminder.PostReminderCalendarSync
import com.pocketweibo.reminder.ReminderRepeatRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext


private const val REMINDER_LOG_TAG = "PW_Reminder"

data class CalendarBackfillResult(val synced: Int, val failed: Int)

internal class RepositoryReminderDelegate(
    private val identityDao: IdentityDao,
    private val postDao: PostDao,
    private val postReminderDao: PostReminderDao,
    private val postReminderFiringDao: PostReminderFiringDao,
    private val context: Context,
) {
suspend fun schedulePostReminder(
    postId: Long,
    fireAtMillis: Long,
    repeatRule: String = ReminderRepeatRule.NONE
) {
    withContext(Dispatchers.IO) {
        cancelPostRemindersInternal(postId)
        val rowId = postReminderDao.insert(
            PostReminderEntity(
                postId = postId,
                fireAtMillis = fireAtMillis,
                repeatRule = repeatRule
            )
        )
        DiagnosticLog.d(
            REMINDER_LOG_TAG,
            "DB insert reminder rowId=$rowId postId=$postId fireAtMillis=$fireAtMillis repeat=$repeatRule"
        )
        PostReminderAlarmScheduler.schedule(context, rowId, postId, fireAtMillis)
        syncReminderToCalendar(rowId, postId, fireAtMillis, repeatRule)
    }
}

/**
 * Creates a system-calendar event for [reminderId] when calendar sync is enabled.
 * Returns `true` when an event was created and its ID stored.
 */
internal suspend fun syncReminderToCalendar(
    reminderId: Long,
    postId: Long,
    fireAtMillis: Long,
    repeatRule: String,
): Boolean {
    if (!UiPreferences.isCalendarSyncEnabled(context)) return false
    if (!PostReminderCalendarSync.hasPermissions(context)) {
        DiagnosticLog.w(REMINDER_LOG_TAG, "calendar sync on but permission missing; skip reminder=$reminderId")
        return false
    }
    val calendarId = PostReminderCalendarSync.findWritableCalendarId(context) ?: run {
        DiagnosticLog.w(REMINDER_LOG_TAG, "calendar sync on but no writable calendar; skip reminder=$reminderId")
        return false
    }
    val post = postDao.getPostEntityById(postId) ?: return false
    val identityName = post.identityId?.let { identityDao.getIdentityById(it)?.name }
    val preview = post.content.trim().replace('\n', ' ').take(60)
    val title = if (preview.isBlank()) {
        context.getString(R.string.calendar_event_title)
    } else {
        context.getString(R.string.calendar_event_title_with_preview, preview)
    }
    val description = buildString {
        if (!identityName.isNullOrBlank()) append(identityName).append(": ")
        append(post.content)
    }
    val event = PostReminderCalendarSync.createEvent(
        context = context,
        calendarId = calendarId,
        title = title,
        description = description,
        startMillis = fireAtMillis,
        repeatRule = repeatRule,
    ) ?: return false
    postReminderDao.updateCalendarIds(reminderId, event.eventId, event.calendarId)
    return true
}

/**
 * Writes every pending reminder that has no calendar event yet. Used after the user enables
 * calendar sync, and safe to call repeatedly.
 */
suspend fun backfillRemindersToCalendar(): CalendarBackfillResult = withContext(Dispatchers.IO) {
    var synced = 0
    var failed = 0
    val rows = postReminderDao.listAll()
    for (row in rows) {
        if (row.calendarEventId != null) continue
        if (syncReminderToCalendar(row.id, row.postId, row.fireAtMillis, row.repeatRule)) {
            synced++
        } else {
            failed++
        }
    }
    DiagnosticLog.d(REMINDER_LOG_TAG, "calendar backfill synced=$synced failed=$failed")
    CalendarBackfillResult(synced, failed)
}

/** Deletes every app-created calendar event and clears stored calendar IDs. */
suspend fun removeAllCalendarEvents() = withContext(Dispatchers.IO) {
    val rows = postReminderDao.listAll()
    for (row in rows) {
        row.calendarEventId?.let { PostReminderCalendarSync.deleteEvent(context, it) }
    }
    postReminderDao.clearAllCalendarIds()
    DiagnosticLog.d(REMINDER_LOG_TAG, "removed app calendar events count=${rows.count { it.calendarEventId != null }}")
}

/**
 * Re-register [AlarmManager] from DB (source of truth). Call on process start and after reboot.
 * Overdue rows are delivered immediately so notifications are not silently lost.
 */
suspend fun rescheduleAllPostRemindersFromDb() = withContext(Dispatchers.IO) {
    val rows = postReminderDao.listAll()
    val now = System.currentTimeMillis()
    DiagnosticLog.d(REMINDER_LOG_TAG, "rescheduleAllFromDb count=${rows.size} now=$now")
    for (r in rows) {
        if (r.fireAtMillis <= now) {
            DiagnosticLog.w(
                REMINDER_LOG_TAG,
                "stale reminder id=${r.id} postId=${r.postId} fireAt=${r.fireAtMillis} — immediate recovery"
            )
            PostReminderAlarmScheduler.deliverImmediately(context, r.id, r.postId)
        } else {
            PostReminderAlarmScheduler.schedule(context, r.id, r.postId, r.fireAtMillis)
        }
    }
}

internal suspend fun cancelPostRemindersInternal(postId: Long) {
    val rows = postReminderDao.listForPost(postId)
    for (r in rows) {
        PostReminderAlarmScheduler.cancel(context, r.id, r.postId)
        r.calendarEventId?.let { PostReminderCalendarSync.deleteEvent(context, it) }
    }
    postReminderDao.deleteByPostId(postId)
}

fun observePendingRemindersWithPreview(): Flow<List<PostReminderWithPreview>> =
    postReminderDao.observePendingRemindersWithPreview()

/** Pending reminders keyed by post, used for feed markers and post detail. */
fun observePostReminders(): Flow<List<PostReminderEntity>> =
    postReminderDao.observeAll()

/** Last actual notification per post; drives the reminder-based TODO exception. */
fun observeLastReminderFirings(): Flow<List<LastReminderFiring>> =
    postReminderFiringDao.observeLastFiringByPost()

suspend fun cancelReminderById(reminderId: Long) {
    withContext(Dispatchers.IO) {
        val row = postReminderDao.getById(reminderId) ?: return@withContext
        PostReminderAlarmScheduler.cancel(context, row.id, row.postId)
        row.calendarEventId?.let { PostReminderCalendarSync.deleteEvent(context, it) }
        postReminderDao.deleteById(reminderId)
    }
}
}
