package com.pocketweibo.reminder

import com.pocketweibo.ui.reminder.nextLunarMonthDayEpochDay
import com.pocketweibo.ui.reminder.solarToLunarDate
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Stored in [com.pocketweibo.data.local.entity.PostReminderEntity.repeatRule].
 */
object ReminderRepeatRule {
    const val NONE = "NONE"
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    /** Next fire on the next calendar weekday (Mon–Fri) at the same local time. */
    const val WORKDAYS = "WORKDAYS"
    /** Same Gregorian month/day next year. */
    const val YEARLY = "YEARLY"
    /** Same Chinese lunar month/day next lunar year (not a fixed 365-day offset). */
    const val LUNAR_YEARLY = "LUNAR_YEARLY"

    private val REPEATING_RULES = setOf(DAILY, WEEKLY, MONTHLY, WORKDAYS, YEARLY, LUNAR_YEARLY)

    /** All options offered by the reminder picker, in display order. */
    val SELECTABLE_RULES: List<String> = listOf(
        NONE, DAILY, WORKDAYS, WEEKLY, MONTHLY, YEARLY, LUNAR_YEARLY
    )

    /** One-tap choices exposed directly in the single-row repeat selector; the rest use the dialog. */
    val QUICK_RULES: List<String> = listOf(NONE, DAILY)

    fun isRepeating(rule: String): Boolean = rule in REPEATING_RULES

    /** Maps a stored or incoming rule to a selectable picker rule; unknown values fall back to NONE. */
    fun normalizeSelectable(rule: String): String =
        if (rule in SELECTABLE_RULES) rule else NONE

    /**
     * RFC 5545 RRULE for a system calendar event, or `null` for a one-shot reminder.
     * The event start time carries the local clock time, so no BYHOUR/BYMINUTE is needed.
     * Lunar-yearly recurrence cannot be expressed as a Gregorian RRULE, so it stays one-shot
     * in the system calendar (the app still repeats it internally).
     */
    fun toCalendarRrule(rule: String): String? = when (rule) {
        DAILY -> "FREQ=DAILY"
        WEEKLY -> "FREQ=WEEKLY"
        MONTHLY -> "FREQ=MONTHLY"
        YEARLY -> "FREQ=YEARLY"
        WORKDAYS -> "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"
        else -> null
    }

    /** Next occurrence in local timezone after [lastFireAtMillis] (exclusive step from that instant). */
    fun computeNextFireAfter(lastFireAtMillis: Long, rule: String): Long? {
        if (!isRepeating(rule)) return null
        val zone = ZoneId.systemDefault()
        val zdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(lastFireAtMillis), zone)
        if (rule == LUNAR_YEARLY) return computeNextLunarYearlyAfter(zdt, zone)
        val next = when (rule) {
            DAILY -> zdt.plusDays(1)
            WEEKLY -> zdt.plusWeeks(1)
            MONTHLY -> zdt.plusMonths(1)
            YEARLY -> zdt.plusYears(1)
            WORKDAYS -> {
                var n = zdt.plusDays(1)
                while (n.dayOfWeek == DayOfWeek.SATURDAY || n.dayOfWeek == DayOfWeek.SUNDAY) {
                    n = n.plusDays(1)
                }
                n
            }
            else -> return null
        }
        return next.toInstant().toEpochMilli()
    }

    private fun computeNextLunarYearlyAfter(zdt: ZonedDateTime, zone: ZoneId): Long? {
        val startEpochDay = zdt.toLocalDate().toEpochDay()
        val lunar = solarToLunarDate(zdt.toLocalDate()) ?: return null
        val nextEpochDay = if (lunar.isLeapMonth) {
            nextLunarMonthDayEpochDay(startEpochDay, lunar.month, lunar.day, leapOnly = true)
                ?: nextLunarMonthDayEpochDay(startEpochDay, lunar.month, lunar.day, leapOnly = false)
        } else {
            nextLunarMonthDayEpochDay(startEpochDay, lunar.month, lunar.day, leapOnly = false)
        } ?: return null
        return LocalDate.ofEpochDay(nextEpochDay)
            .atTime(zdt.toLocalTime())
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }

    /**
     * Upcoming occurrences after [fireAtMillis], exclusive of that already-scheduled occurrence.
     * Returns fewer than [count] items when the rule is not repeating or a step cannot be computed.
     */
    fun nextOccurrencesAfter(fireAtMillis: Long, rule: String, count: Int): List<Long> {
        if (count <= 0 || !isRepeating(rule)) return emptyList()
        val result = ArrayList<Long>(count)
        var cursor = fireAtMillis
        repeat(count) {
            val next = computeNextFireAfter(cursor, rule) ?: return result
            result.add(next)
            cursor = next
        }
        return result
    }

    /**
     * After a notification at [lastFiredScheduleMillis] (the row's `fireAtMillis` that just rang),
     * returns the next schedule time strictly after [nowMillis].
     */
    fun nextAfterSuccessfulFire(lastFiredScheduleMillis: Long, rule: String, nowMillis: Long): Long? {
        var next = computeNextFireAfter(lastFiredScheduleMillis, rule) ?: return null
        var guard = 0
        while (next <= nowMillis && guard++ < 400) {
            next = computeNextFireAfter(next, rule) ?: return null
        }
        return next
    }
}
