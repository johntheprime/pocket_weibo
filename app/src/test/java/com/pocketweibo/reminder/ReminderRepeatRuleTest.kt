package com.pocketweibo.reminder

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
import com.pocketweibo.ui.reminder.solarToLunarDate

class ReminderRepeatRuleTest {

    @Test
    fun isRepeating_noneFalse() {
        assertFalse(ReminderRepeatRule.isRepeating(ReminderRepeatRule.NONE))
        assertTrue(ReminderRepeatRule.isRepeating(ReminderRepeatRule.DAILY))
        assertTrue(ReminderRepeatRule.isRepeating(ReminderRepeatRule.WORKDAYS))
    }

    @Test
    fun selectableRules_coverEverySupportedRuleOnceInPickerOrder() {
        assertEquals(
            listOf("NONE", "DAILY", "WORKDAYS", "WEEKLY", "MONTHLY", "YEARLY", "LUNAR_YEARLY"),
            ReminderRepeatRule.SELECTABLE_RULES
        )
        assertEquals(ReminderRepeatRule.SELECTABLE_RULES.distinct().size, ReminderRepeatRule.SELECTABLE_RULES.size)
        for (rule in ReminderRepeatRule.SELECTABLE_RULES) {
            assertEquals(rule, ReminderRepeatRule.normalizeSelectable(rule))
            if (rule == ReminderRepeatRule.NONE) {
                assertFalse(ReminderRepeatRule.isRepeating(rule))
            } else {
                assertTrue(ReminderRepeatRule.isRepeating(rule))
            }
        }
        assertEquals(ReminderRepeatRule.NONE, ReminderRepeatRule.normalizeSelectable("BOGUS"))
        assertEquals(ReminderRepeatRule.NONE, ReminderRepeatRule.normalizeSelectable(""))
    }

    @Test
    fun quickRules_exposeOnceAsDefaultAndDailyAsOneTapAlternative() {
        assertEquals(
            listOf(ReminderRepeatRule.NONE, ReminderRepeatRule.DAILY),
            ReminderRepeatRule.QUICK_RULES
        )
        assertEquals(ReminderRepeatRule.NONE, ReminderRepeatRule.QUICK_RULES.first())
        assertEquals(7, ReminderRepeatRule.SELECTABLE_RULES.size)
        assertTrue(ReminderRepeatRule.SELECTABLE_RULES.containsAll(ReminderRepeatRule.QUICK_RULES))
    }

    @Test
    fun computeNext_noneReturnsNull() {
        assertNull(ReminderRepeatRule.computeNextFireAfter(System.currentTimeMillis(), ReminderRepeatRule.NONE))
    }

    @Test
    fun daily_advancesLocalDate() {
        val zone = ZoneId.systemDefault()
        val base = ZonedDateTime.of(2026, 6, 15, 10, 30, 0, 0, zone).toInstant().toEpochMilli()
        val next = ReminderRepeatRule.computeNextFireAfter(base, ReminderRepeatRule.DAILY)!!
        val d0 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(base), zone).toLocalDate()
        val d1 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(next), zone).toLocalDate()
        assertEquals(d0.plusDays(1), d1)
    }

    @Test
    fun weekly_advancesSevenDays() {
        val zone = ZoneId.systemDefault()
        val base = ZonedDateTime.of(2026, 3, 2, 14, 0, 0, 0, zone).toInstant().toEpochMilli()
        val next = ReminderRepeatRule.computeNextFireAfter(base, ReminderRepeatRule.WEEKLY)!!
        val d0 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(base), zone).toLocalDate()
        val d1 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(next), zone).toLocalDate()
        assertEquals(d0.plusDays(7), d1)
    }

    @Test
    fun monthly_advancesOneMonth() {
        val zone = ZoneId.systemDefault()
        val base = ZonedDateTime.of(2026, 1, 31, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val next = ReminderRepeatRule.computeNextFireAfter(base, ReminderRepeatRule.MONTHLY)!!
        val z0 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(base), zone)
        val z1 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(next), zone)
        assertEquals(z0.toLocalDate().plusMonths(1), z1.toLocalDate())
    }

    @Test
    fun workdays_advancesToNextWeekday() {
        val zone = ZoneId.of("Asia/Shanghai")
        val base = ZonedDateTime.of(2026, 1, 14, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val next = ReminderRepeatRule.computeNextFireAfter(base, ReminderRepeatRule.WORKDAYS)!!
        val z1 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(next), zone)
        assertEquals(DayOfWeek.THURSDAY, z1.dayOfWeek)
        assertEquals(LocalDate.of(2026, 1, 15), z1.toLocalDate())
    }

    @Test
    fun workdays_skipsWeekendFromFriday() {
        val zone = ZoneId.of("Asia/Shanghai")
        val base = ZonedDateTime.of(2026, 1, 16, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val next = ReminderRepeatRule.computeNextFireAfter(base, ReminderRepeatRule.WORKDAYS)!!
        val z1 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(next), zone)
        assertEquals(DayOfWeek.MONDAY, z1.dayOfWeek)
        assertEquals(LocalDate.of(2026, 1, 19), z1.toLocalDate())
    }

    @Test
    fun yearly_advancesSameMonthDayNextYear() {
        val zone = ZoneId.of("Asia/Shanghai")
        val base = ZonedDateTime.of(2026, 6, 15, 14, 30, 0, 0, zone).toInstant().toEpochMilli()
        val next = ReminderRepeatRule.computeNextFireAfter(base, ReminderRepeatRule.YEARLY)!!
        val z1 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(next), zone)
        assertEquals(LocalDate.of(2027, 6, 15), z1.toLocalDate())
        assertEquals(14, z1.hour)
        assertEquals(30, z1.minute)
    }

    @Test
    fun lunarYearly_advancesByLunarYearNotFixed365Days() {
        val zone = ZoneId.of("Asia/Shanghai")
        // 2026-02-17 is lunar new year (2026 lunar 1/1); 2027 lunar new year is 2027-02-06.
        val baseDate = LocalDate.of(2026, 2, 17)
        val base = ZonedDateTime.of(baseDate.atTime(10, 0), zone).toInstant().toEpochMilli()
        val next = ReminderRepeatRule.computeNextFireAfter(base, ReminderRepeatRule.LUNAR_YEARLY)!!
        val z1 = ZonedDateTime.ofInstant(Instant.ofEpochMilli(next), zone)
        val lunar = solarToLunarDate(z1.toLocalDate())!!
        assertEquals(LocalDate.of(2027, 2, 6), z1.toLocalDate())
        assertEquals(1, lunar.month)
        assertEquals(1, lunar.day)
        assertEquals(false, lunar.isLeapMonth)
        assertEquals(10, z1.hour)
        // 2026 lunar year is 354 days, not a naive 365-day offset.
        assertEquals(354L, z1.toLocalDate().toEpochDay() - baseDate.toEpochDay())
    }

    @Test
    fun calendarRrule_matchesRepeatRules() {
        assertNull(ReminderRepeatRule.toCalendarRrule(ReminderRepeatRule.NONE))
        assertNull(ReminderRepeatRule.toCalendarRrule("UNKNOWN"))
        assertEquals("FREQ=DAILY", ReminderRepeatRule.toCalendarRrule(ReminderRepeatRule.DAILY))
        assertEquals("FREQ=WEEKLY", ReminderRepeatRule.toCalendarRrule(ReminderRepeatRule.WEEKLY))
        assertEquals("FREQ=MONTHLY", ReminderRepeatRule.toCalendarRrule(ReminderRepeatRule.MONTHLY))
        assertEquals("FREQ=YEARLY", ReminderRepeatRule.toCalendarRrule(ReminderRepeatRule.YEARLY))
        assertNull(ReminderRepeatRule.toCalendarRrule(ReminderRepeatRule.LUNAR_YEARLY))
        assertEquals(
            "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR",
            ReminderRepeatRule.toCalendarRrule(ReminderRepeatRule.WORKDAYS)
        )
    }

    @Test
    fun nextOccurrencesAfter_returnsRequestedCountForRepeatingRules() {
        val zone = ZoneId.of("Asia/Shanghai")
        val base = ZonedDateTime.of(2026, 6, 15, 10, 30, 0, 0, zone).toInstant().toEpochMilli()
        val daily = ReminderRepeatRule.nextOccurrencesAfter(base, ReminderRepeatRule.DAILY, 2)
        assertEquals(2, daily.size)
        assertEquals(
            LocalDate.of(2026, 6, 16),
            ZonedDateTime.ofInstant(Instant.ofEpochMilli(daily[0]), zone).toLocalDate()
        )
        assertEquals(
            LocalDate.of(2026, 6, 17),
            ZonedDateTime.ofInstant(Instant.ofEpochMilli(daily[1]), zone).toLocalDate()
        )
        val friday = ZonedDateTime.of(2026, 1, 16, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val workdays = ReminderRepeatRule.nextOccurrencesAfter(friday, ReminderRepeatRule.WORKDAYS, 2)
        assertEquals(
            listOf(LocalDate.of(2026, 1, 19), LocalDate.of(2026, 1, 20)),
            workdays.map {
                ZonedDateTime.ofInstant(Instant.ofEpochMilli(it), zone).toLocalDate()
            }
        )
        val yearly = ReminderRepeatRule.nextOccurrencesAfter(base, ReminderRepeatRule.YEARLY, 2)
        assertEquals(
            listOf(LocalDate.of(2027, 6, 15), LocalDate.of(2028, 6, 15)),
            yearly.map {
                ZonedDateTime.ofInstant(Instant.ofEpochMilli(it), zone).toLocalDate()
            }
        )
    }

    @Test
    fun nextOccurrencesAfter_handlesNonRepeatingAndZeroCount() {
        val base = System.currentTimeMillis()
        assertTrue(ReminderRepeatRule.nextOccurrencesAfter(base, ReminderRepeatRule.NONE, 2).isEmpty())
        assertTrue(ReminderRepeatRule.nextOccurrencesAfter(base, "UNKNOWN", 2).isEmpty())
        assertTrue(ReminderRepeatRule.nextOccurrencesAfter(base, ReminderRepeatRule.DAILY, 0).isEmpty())
        assertEquals(1, ReminderRepeatRule.nextOccurrencesAfter(base, ReminderRepeatRule.DAILY, 1).size)
    }

    @Test
    fun nextAfterSuccessfulFire_skipsPastOccurrences() {
        val zone = ZoneId.systemDefault()
        val fired = ZonedDateTime.of(2026, 1, 1, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val now = ZonedDateTime.of(2026, 1, 5, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val next = ReminderRepeatRule.nextAfterSuccessfulFire(fired, ReminderRepeatRule.DAILY, now)!!
        assertTrue(next > now)
        val nextDay = ZonedDateTime.ofInstant(Instant.ofEpochMilli(next), zone).toLocalDate()
        assertEquals(ZonedDateTime.of(2026, 1, 6, 9, 0, 0, 0, zone).toLocalDate(), nextDay)
    }
}
