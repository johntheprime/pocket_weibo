package com.pocketweibo.ui.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderFormatTest {

    private val zone = ZoneId.of("Asia/Shanghai")

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 9): Long =
        ZonedDateTime.of(year, month, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun upcomingWithinCurrentYearOmitsYear() {
        val now = millis(2026, 6, 15)
        val upcoming = listOf(
            millis(2026, 6, 16),
            millis(2026, 6, 17)
        )
        assertFalse(reminderUpcomingNeedsYear(upcoming, now, zone))
    }

    @Test
    fun upcomingCrossingIntoNextYearIncludesYearForAll() {
        val now = millis(2026, 12, 30)
        val mixed = listOf(
            millis(2026, 12, 31),
            millis(2027, 1, 1)
        )
        assertTrue(reminderUpcomingNeedsYear(mixed, now, zone))
        val nextYearOnly = listOf(
            millis(2027, 6, 15),
            millis(2028, 6, 15)
        )
        assertTrue(reminderUpcomingNeedsYear(nextYearOnly, now, zone))
    }

    @Test
    fun yearlyUpcomingAlwaysCrossesYear() {
        val now = millis(2026, 12, 27)
        val next = listOf(
            millis(2027, 12, 27),
            millis(2028, 12, 27)
        )
        assertTrue(reminderUpcomingNeedsYear(next, now, zone))
    }
}
