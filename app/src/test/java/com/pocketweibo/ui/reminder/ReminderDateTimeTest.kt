package com.pocketweibo.ui.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Pure rules behind the redesigned unified reminder date & time picker. */
class ReminderDateTimeTest {

    private val utc = ZoneId.of("UTC")

    private fun millis(text: String): Long = Instant.parse(text).toEpochMilli()

    @Test
    fun defaultFireAtRoundsUpToTheNextFullHour() {
        assertEquals(
            millis("2026-12-20T11:00:00Z"),
            reminderDefaultFireAt(millis("2026-12-20T10:15:42Z"), utc)
        )
        assertEquals(
            millis("2026-12-21T00:00:00Z"),
            reminderDefaultFireAt(millis("2026-12-20T23:30:00Z"), utc)
        )
    }

    @Test
    fun defaultFireAtAlwaysMovesForwardEvenOnTheHour() {
        assertEquals(
            millis("2026-12-20T11:00:00Z"),
            reminderDefaultFireAt(millis("2026-12-20T10:00:00Z"), utc)
        )
    }

    @Test
    fun validityRequiresMoreThanFiveSecondsLead() {
        val now = millis("2026-12-20T10:00:00Z")
        assertFalse(isReminderFireTimeValid(now, now))
        assertFalse(isReminderFireTimeValid(now + 5_000L, now))
        assertTrue(isReminderFireTimeValid(now + 5_001L, now))
        assertFalse(isReminderFireTimeValid(now - 60_000L, now))
    }

    @Test
    fun monthGridStartsOnLocaleFirstDayAndAlwaysHasSixWeeks() {
        // 2026-02-01 is a Sunday, 28 days.
        val sundayFirst = buildReminderMonthCells(2026, 2, DayOfWeek.SUNDAY)
        assertEquals(42, sundayFirst.size)
        assertEquals(1, sundayFirst.first().dayOfMonth)
        assertNull(sundayFirst[28].dayOfMonth)
        assertEquals(LocalDate.of(2026, 2, 28).toEpochDay(), sundayFirst[27].epochDay)

        val mondayFirst = buildReminderMonthCells(2026, 2, DayOfWeek.MONDAY)
        assertEquals(42, mondayFirst.size)
        assertTrue((0 until 6).all { mondayFirst[it].dayOfMonth == null })
        assertEquals(1, mondayFirst[6].dayOfMonth)
        assertNull(mondayFirst[34].dayOfMonth)
    }

    @Test
    fun monthStartingOnMondayShiftsForSundayFirstLocales() {
        // 2026-06-01 is a Monday, 30 days.
        val mondayFirst = buildReminderMonthCells(2026, 6, DayOfWeek.MONDAY)
        assertEquals(1, mondayFirst.first().dayOfMonth)
        assertEquals(30, mondayFirst[29].dayOfMonth)
        assertNull(mondayFirst[30].dayOfMonth)

        val sundayFirst = buildReminderMonthCells(2026, 6, DayOfWeek.SUNDAY)
        assertNull(sundayFirst.first().dayOfMonth)
        assertEquals(1, sundayFirst[1].dayOfMonth)
        assertEquals(30, sundayFirst[30].dayOfMonth)
    }

    @Test
    fun leapFebruaryIncludesDay29() {
        val cells = buildReminderMonthCells(2028, 2, DayOfWeek.MONDAY)
        assertEquals(42, cells.size)
        val days = cells.mapNotNull { it.dayOfMonth }
        assertEquals((1..29).toList(), days)
        assertEquals(LocalDate.of(2028, 2, 29).toEpochDay(), cells.first { it.dayOfMonth == 29 }.epochDay)
    }

    @Test
    fun dateTimeConversionUsesProvidedZoneAndClampsClockValues() {
        val epochDay = LocalDate.of(2026, 12, 20).toEpochDay()
        assertEquals(
            millis("2026-12-20T09:30:00Z"),
            dateTimeToEpochMillis(epochDay, 9, 30, utc)
        )
        assertEquals(
            millis("2026-12-20T23:59:00Z"),
            dateTimeToEpochMillis(epochDay, 99, 99, utc)
        )
    }

    @Test
    fun nextAtQuickTimeRollsToTomorrowWhenTodayAlreadyPast() {
        val nowBefore = millis("2026-12-20T10:00:00Z")
        assertEquals(
            millis("2026-12-20T20:00:00Z"),
            millisNextAt(20, 0, nowBefore, utc)
        )
        val nowAfter = millis("2026-12-20T21:00:00Z")
        assertEquals(
            millis("2026-12-21T20:00:00Z"),
            millisNextAt(20, 0, nowAfter, utc)
        )
        assertEquals(
            millis("2026-12-21T09:00:00Z"),
            millisTomorrowAt(9, 0, nowBefore, utc)
        )
    }

    @Test
    fun pendingReminderCanBeCancelledDirectlyOnlyWithinThreeDays() {
        val now = millis("2026-12-20T10:00:00Z")
        assertTrue(canCancelPendingReminderDirectly(now + 60_000L, now))
        assertTrue(
            canCancelPendingReminderDirectly(
                now + PENDING_REMINDER_DIRECT_CANCEL_WINDOW_MS,
                now
            )
        )
        assertFalse(
            canCancelPendingReminderDirectly(
                now + PENDING_REMINDER_DIRECT_CANCEL_WINDOW_MS + 1L,
                now
            )
        )
    }

    @Test
    fun monthJumpPreservesDayClampsMonthLengthAndNeverBeforeToday() {
        val today = LocalDate.of(2026, 12, 27)
        // Remote month preserves the selected day-of-month.
        assertEquals(
            LocalDate.of(2028, 5, 15),
            reminderMonthJumpTargetDate(LocalDate.of(2027, 3, 15), today, 2028, 5)
        )
        // Jan 31 -> Feb clamps to 28 in non-leap year and 29 in leap year.
        assertEquals(
            LocalDate.of(2027, 2, 28),
            reminderMonthJumpTargetDate(LocalDate.of(2027, 1, 31), today, 2027, 2)
        )
        assertEquals(
            LocalDate.of(2028, 2, 29),
            reminderMonthJumpTargetDate(LocalDate.of(2028, 1, 31), today, 2028, 2)
        )
        // Jumping to current month on an already-past day falls back to today.
        assertEquals(
            today,
            reminderMonthJumpTargetDate(LocalDate.of(2026, 12, 20), today, 2026, 12)
        )
        // Future day in current month is preserved.
        assertEquals(
            LocalDate.of(2026, 12, 30),
            reminderMonthJumpTargetDate(LocalDate.of(2026, 11, 30), today, 2026, 12)
        )
    }

    @Test
    fun localDateExtractionMatchesZone() {
        val fireAt = ZonedDateTime.of(2026, 12, 20, 0, 15, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals(LocalDate.of(2026, 12, 20), reminderLocalDate(fireAt, utc))
        val shanghai = ZoneId.of("Asia/Shanghai")
        assertEquals(LocalDate.of(2026, 12, 20), reminderLocalDate(fireAt, shanghai))
    }
}
