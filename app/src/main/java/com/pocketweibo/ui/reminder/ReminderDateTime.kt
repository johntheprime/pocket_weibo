package com.pocketweibo.ui.reminder

import android.content.Context
import android.text.format.DateFormat
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal const val REMINDER_MIN_LEAD_MS = 5_000L
internal const val REMINDER_QUICK_WEEK_DAYS = 7L

/**
 * Sensible starting point for a custom reminder: the next full hour (local time).
 * Always at least a few seconds in the future and easy to adjust with the clock picker.
 */
internal fun reminderDefaultFireAt(
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Long = Instant.ofEpochMilli(nowMillis)
    .atZone(zone)
    .truncatedTo(ChronoUnit.HOURS)
    .plusHours(1)
    .toInstant()
    .toEpochMilli()

/** Same lead-time rule used by every reminder scheduling path (detail, home, compose). */
internal fun isReminderFireTimeValid(fireAtMillis: Long, nowMillis: Long): Boolean =
    fireAtMillis > nowMillis + REMINDER_MIN_LEAD_MS

internal fun reminderLocalDate(fireAtMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(fireAtMillis).atZone(zone).toLocalDate()

/** Pending reminders further out than this window cannot be cancelled from the Me list; cancel from the post detail instead. */
internal const val PENDING_REMINDER_DIRECT_CANCEL_WINDOW_MS = 3L * 24 * 60 * 60 * 1000

internal fun canCancelPendingReminderDirectly(fireAtMillis: Long, nowMillis: Long): Boolean =
    fireAtMillis - nowMillis <= PENDING_REMINDER_DIRECT_CANCEL_WINDOW_MS

/** Next local occurrence of hour:minute (today if still valid, otherwise tomorrow). */
internal fun millisNextAt(
    hour: Int,
    minute: Int,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
): Long {
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val h = hour.coerceIn(0, 23)
    val m = minute.coerceIn(0, 59)
    val todayMillis = today.atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    val chosen = if (isReminderFireTimeValid(todayMillis, nowMillis)) today else today.plusDays(1)
    return chosen.atTime(h, m).atZone(zone).toInstant().toEpochMilli()
}

/** Local tomorrow at hour:minute relative to [nowMillis]. */
internal fun millisTomorrowAt(
    hour: Int,
    minute: Int,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
): Long {
    val tomorrow = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().plusDays(1)
    return tomorrow.atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        .atZone(zone)
        .toInstant()
        .toEpochMilli()
}

internal fun formatReminderMonthShort(context: Context, month: Int): String {
    val locale = reminderLocale(context)
    val date = LocalDate.of(2000, month.coerceIn(1, 12), 1)
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return SimpleDateFormat("MMM", locale).format(Date(date))
}

internal fun dateTimeToEpochMillis(
    epochDay: Long,
    hour: Int,
    minute: Int,
    zone: ZoneId = ZoneId.systemDefault()
): Long = LocalDate.ofEpochDay(epochDay)
    .atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    .atZone(zone)
    .toInstant()
    .toEpochMilli()

internal data class ReminderMonthCell(
    val dayOfMonth: Int?,
    val epochDay: Long?
)

/**
 * Fixed 6-week (42 cell) month grid so the calendar card never changes height when paging months.
 * [firstDayOfWeek] comes from the user's locale.
 */
internal fun buildReminderMonthCells(
    year: Int,
    month: Int,
    firstDayOfWeek: DayOfWeek
): List<ReminderMonthCell> {
    val first = YearMonth.of(year, month).atDay(1)
    val leading = (first.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val cells = ArrayList<ReminderMonthCell>(42)
    repeat(leading) { cells += ReminderMonthCell(null, null) }
    for (day in 1..first.lengthOfMonth()) {
        cells += ReminderMonthCell(day, first.withDayOfMonth(day).toEpochDay())
    }
    while (cells.size < 42) cells += ReminderMonthCell(null, null)
    return cells
}

internal fun reminderLocale(context: Context): Locale =
    context.resources.configuration.locales[0] ?: Locale.getDefault()

private fun shortWeekday(locale: Locale, date: LocalDate): String {
    // Calendar.SUNDAY = 1 … SATURDAY = 7; DayOfWeek.value is MONDAY = 1 … SUNDAY = 7.
    val calendarIndex = date.dayOfWeek.value % 7 + 1
    return DateFormatSymbols.getInstance(locale).shortWeekdays[calendarIndex]
}

private fun isChineseLocale(locale: Locale): Boolean = locale.language.equals("zh", ignoreCase = true)

/** Locale-ordered date such as “Sun, Dec 21” or “12月21日 周日”. */
internal fun formatReminderDate(context: Context, millis: Long, includeYear: Boolean): String {
    val locale = reminderLocale(context)
    val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return if (isChineseLocale(locale)) {
        val pattern = if (includeYear) "yyyy年M月d日" else "M月d日"
        val datePart = SimpleDateFormat(pattern, locale).format(Date(millis))
        "$datePart ${shortWeekday(locale, date)}"
    } else {
        val pattern = if (includeYear) "MMM d, yyyy" else "MMM d"
        val datePart = SimpleDateFormat(pattern, locale).format(Date(millis))
        "${shortWeekday(locale, date)}, $datePart"
    }
}

internal fun formatReminderMonth(context: Context, year: Int, month: Int): String {
    val locale = reminderLocale(context)
    if (isChineseLocale(locale)) return "${year}年${month}月"
    val millis = YearMonth.of(year, month)
        .atDay(1)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    return SimpleDateFormat("MMMM yyyy", locale).format(Date(millis))
}

/** System 12/24-hour preference, matching the reminder rows elsewhere in the app. */
internal fun formatReminderClock(context: Context, hour: Int, minute: Int): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return DateFormat.getTimeFormat(context).format(calendar.time)
}

/**
 * Target date when jumping the calendar to [year]-[month]: keeps the selected day-of-month
 * (clamped to the target month's length) and never lands before [today].
 */
internal fun reminderMonthJumpTargetDate(
    selectedDate: LocalDate,
    today: LocalDate,
    year: Int,
    month: Int
): LocalDate {
    val ym = YearMonth.of(year, month)
    val day = selectedDate.dayOfMonth.coerceAtMost(ym.lengthOfMonth())
    val candidate = ym.atDay(day)
    return if (candidate.isBefore(today)) today else candidate
}

/** Localized short weekday headers ordered from the locale's first day of week. */
internal fun reminderWeekdayHeaders(
    context: Context,
    firstDayOfWeek: DayOfWeek
): List<String> {
    val shortWeekdays = DateFormatSymbols.getInstance(reminderLocale(context)).shortWeekdays
    return (0..6).map { offset ->
        val dayValue = ((firstDayOfWeek.value - 1 + offset) % 7) + 1
        shortWeekdays[dayValue % 7 + 1]
    }
}
