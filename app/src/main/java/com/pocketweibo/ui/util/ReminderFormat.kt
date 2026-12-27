package com.pocketweibo.ui.util

import android.content.res.Resources
import com.pocketweibo.R
import com.pocketweibo.reminder.ReminderRepeatRule
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private fun Resources.appLocale(): Locale = configuration.locales[0] ?: Locale.getDefault()

fun Resources.formatReminderFireAt(fireAtMillis: Long, includeYear: Boolean = false): String {
    val patternRes = if (includeYear) {
        R.string.reminder_fire_at_pattern_with_year
    } else {
        R.string.reminder_fire_at_pattern
    }
    val fmt = SimpleDateFormat(getString(patternRes), appLocale())
    return fmt.format(Date(fireAtMillis))
}

/**
 * True when any of [upcomingOccurrences] falls outside the calendar year of [nowMillis].
 * In that case every upcoming time includes its year so dates across a year boundary stay
 * unambiguous.
 */
internal fun reminderUpcomingNeedsYear(
    upcomingOccurrences: List<Long>,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Boolean {
    val currentYear = Instant.ofEpochMilli(nowMillis).atZone(zone).year
    return upcomingOccurrences.any { Instant.ofEpochMilli(it).atZone(zone).year != currentYear }
}

/** Short repeat label ("daily", "weekdays", …) or `null` for a one-shot reminder. */
fun Resources.reminderRepeatShortLabel(rule: String): String? = when (rule) {
    ReminderRepeatRule.DAILY -> getString(R.string.reminder_repeat_short_daily)
    ReminderRepeatRule.WORKDAYS -> getString(R.string.reminder_repeat_short_workdays)
    ReminderRepeatRule.WEEKLY -> getString(R.string.reminder_repeat_short_weekly)
    ReminderRepeatRule.MONTHLY -> getString(R.string.reminder_repeat_short_monthly)
    ReminderRepeatRule.YEARLY -> getString(R.string.reminder_repeat_short_yearly)
    ReminderRepeatRule.LUNAR_YEARLY -> getString(R.string.reminder_repeat_short_lunar_yearly)
    else -> null
}

fun Resources.formatTimeUntilFire(fireAtMillis: Long, nowMillis: Long): String {
    val rem = fireAtMillis - nowMillis
    if (rem <= 0L) return getString(R.string.reminder_due_soon)
    if (rem < 60_000L) return getString(R.string.reminder_in_under_minute)
    val totalMin = rem / 60_000L
    val days = totalMin / (24 * 60)
    val hours = (totalMin % (24 * 60)) / 60
    val minutes = totalMin % 60
    return when {
        days > 0L && hours == 0L ->
            getQuantityString(R.plurals.reminder_in_days_future, days.toInt(), days.toInt())
        days > 0L ->
            getString(R.string.reminder_in_days_hours_future, days.toInt(), hours.toInt())
        hours == 0L ->
            getQuantityString(R.plurals.reminder_in_minutes_future, minutes.toInt(), minutes.toInt())
        minutes == 0L ->
            getQuantityString(R.plurals.reminder_in_hours_future, hours.toInt(), hours.toInt())
        else -> getString(R.string.reminder_in_mixed_future, hours.toInt(), minutes.toInt())
    }
}
