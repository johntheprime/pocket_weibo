package com.pocketweibo.ui.screens.me

import android.content.Context
import android.text.format.DateFormat
import com.pocketweibo.R
import com.pocketweibo.data.local.entity.IdentityEntity
import java.util.Calendar

/**
 * Identity schedule repeat days use the storage contract of [com.pocketweibo.reminder.IdentityScheduleNextFire]:
 * Mon = 1 … Sun = 7, comma separated, blank means every day.
 */
internal val ALL_SCHEDULE_DAYS: Set<Int> = (1..7).toSet()
internal val WEEKDAY_SCHEDULE_DAYS: Set<Int> = (1..5).toSet()
internal val WEEKEND_SCHEDULE_DAYS: Set<Int> = setOf(6, 7)

/** Blank means every day; invalid values fall back to every day instead of an impossible empty schedule. */
internal fun parseScheduleDays(daysOfWeek: String): Set<Int> {
    if (daysOfWeek.isBlank()) return ALL_SCHEDULE_DAYS
    val parsed = daysOfWeek.split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .toSet()
    return parsed.ifEmpty { ALL_SCHEDULE_DAYS }
}

/** All seven days are normalized back to the canonical blank ("every day") value. */
internal fun encodeScheduleDays(days: Set<Int>): String {
    val clean = days.filter { it in 1..7 }.toSet()
    if (clean.isEmpty() || clean.size == 7) return ""
    return clean.sorted().joinToString(",")
}

/** At least one repeat day always stays selected. */
internal fun toggleScheduleDay(days: Set<Int>, day: Int): Set<Int> {
    if (day !in 1..7) return days
    if (day in days) return if (days.size == 1) days else days - day
    return days + day
}

/** Case-insensitive picker search across the fields shown (or useful) on an identity row. */
internal fun filterScheduleIdentities(
    identities: List<IdentityEntity>,
    query: String
): List<IdentityEntity> {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return identities
    return identities.filter { identity ->
        listOf(identity.name, identity.nationality, identity.occupation)
            .any { it.lowercase().contains(needle) }
    }
}

/** Compact one-line subtitle for identity rows; empty when the identity has no profile details. */
internal fun identityMetaLine(identity: IdentityEntity): String =
    listOf(identity.nationality, identity.occupation)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" · ")

private fun fullDayLabelRes(day: Int): Int = when (day) {
    1 -> R.string.schedule_day_mon
    2 -> R.string.schedule_day_tue
    3 -> R.string.schedule_day_wed
    4 -> R.string.schedule_day_thu
    5 -> R.string.schedule_day_fri
    6 -> R.string.schedule_day_sat
    else -> R.string.schedule_day_sun
}

private fun shortDayLabelRes(day: Int): Int = when (day) {
    1 -> R.string.schedule_day_short_mon
    2 -> R.string.schedule_day_short_tue
    3 -> R.string.schedule_day_short_wed
    4 -> R.string.schedule_day_short_thu
    5 -> R.string.schedule_day_short_fri
    6 -> R.string.schedule_day_short_sat
    else -> R.string.schedule_day_short_sun
}

internal fun scheduleDayLabel(context: Context, day: Int): String =
    context.getString(fullDayLabelRes(day))

internal fun scheduleDayShortLabel(context: Context, day: Int): String =
    context.getString(shortDayLabelRes(day))

/** Human repeat summary: every day, weekdays, weekends, or an ordered list such as "Mon, Wed". */
internal fun formatScheduleDays(context: Context, days: Set<Int>): String {
    val valid = days.filter { it in 1..7 }.toSet().ifEmpty { ALL_SCHEDULE_DAYS }
    return when (valid) {
        ALL_SCHEDULE_DAYS -> context.getString(R.string.schedule_every_day)
        WEEKDAY_SCHEDULE_DAYS -> context.getString(R.string.schedule_label_weekdays)
        WEEKEND_SCHEDULE_DAYS -> context.getString(R.string.schedule_label_weekends)
        else -> (1..7).filter { it in valid }
            .joinToString(context.getString(R.string.schedule_days_separator)) { day ->
                scheduleDayLabel(context, day)
            }
    }
}

internal fun formatScheduleDays(context: Context, daysOfWeek: String): String =
    formatScheduleDays(context, parseScheduleDays(daysOfWeek))

/** Locale-aware clock label; follows the system 12/24-hour preference. */
internal fun formatScheduleClock(context: Context, hour: Int, minute: Int): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return DateFormat.getTimeFormat(context).format(calendar.time)
}
