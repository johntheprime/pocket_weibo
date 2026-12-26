package com.pocketweibo.ui.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

/**
 * F-135: verifies ChineseLunarCalendar against well-known Chinese New Year, Mid-Autumn
 * and leap-month dates from 1900-2100 tables, plus compact calendar cell labels.
 */
class ChineseLunarCalendarTest {

    @Test
    fun `chinese new year dates match known values`() {
        val known = mapOf(
            LocalDate.of(2020, 1, 25) to (2020 to 1),
            LocalDate.of(2021, 2, 12) to (2021 to 1),
            LocalDate.of(2022, 2, 1) to (2022 to 1),
            LocalDate.of(2023, 1, 22) to (2023 to 1),
            LocalDate.of(2024, 2, 10) to (2024 to 1),
            LocalDate.of(2025, 1, 29) to (2025 to 1),
            LocalDate.of(2026, 2, 17) to (2026 to 1)
        )
        known.forEach { (solar, expected) ->
            val lunar = solarToLunarDate(solar)
            assertNotNull("conversion failed for $solar", lunar)
            assertEquals("year mismatch for $solar", expected.first, lunar!!.year)
            assertEquals("month mismatch for $solar", expected.second, lunar.month)
            assertEquals("day should be 1 for CNY $solar", 1, lunar.day)
            assertEquals("CNY is never leap for $solar", false, lunar.isLeapMonth)
        }
    }

    @Test
    fun `mid autumn dates match lunar august 15`() {
        listOf(
            LocalDate.of(2023, 9, 29),
            LocalDate.of(2024, 9, 17),
            LocalDate.of(2025, 10, 6),
            LocalDate.of(2026, 9, 25)
        ).forEach { solar ->
            val lunar = solarToLunarDate(solar)
            assertEquals("$solar should be lunar 8/15", LunarDate(solar.year, 8, 15, false), lunar)
        }
    }

    @Test
    fun `base epoch 1900-01-31 is lunar 1900 month 1 day 1`() {
        val lunar = solarToLunarDate(LocalDate.of(1900, 1, 31))!!
        assertEquals(1900, lunar.year)
        assertEquals(1, lunar.month)
        assertEquals(1, lunar.day)
        assertEquals("正月", lunarCellLabel(lunar))
    }

    @Test
    fun `1900-01-30 before base returns null`() {
        assertNull(solarToLunarDate(LocalDate.of(1900, 1, 30)))
    }

    @Test
    fun `2023 leap month 2 exists and labels its own month name`() {
        // 2023-03-22 is 闰二月初一
        val lunar = solarToLunarDate(LocalDate.of(2023, 3, 22))!!
        assertEquals(2023, lunar.year)
        assertEquals(2, lunar.month)
        assertEquals(1, lunar.day)
        assertEquals(true, lunar.isLeapMonth)
        assertEquals("闰二月", lunarCellLabel(lunar))
        assertEquals("閏二月", lunarCellLabel(lunar, traditional = true))
    }

    @Test
    fun `2025 leap month 6 exists and labels leap sixth month`() {
        // 2025-07-25 is 闰六月初一
        val lunar = solarToLunarDate(LocalDate.of(2025, 7, 25))!!
        assertEquals(6, lunar.month)
        assertEquals(1, lunar.day)
        assertEquals(true, lunar.isLeapMonth)
        assertEquals("闰六月", lunarCellLabel(lunar))
        assertEquals("閏六月", lunarCellLabel(lunar, traditional = true))
    }

    @Test
    fun `2024 full year consecutive days produce contiguous lunar dates`() {
        var date = LocalDate.of(2024, 1, 1)
        val firstDate = date
        var previous = solarToLunarDate(date)!!
        while (date.year == 2024) {
            val lunar = solarToLunarDate(date)
            assertNotNull("null at $date", lunar)
            if (lunar != null) {
                assertTrue("month out of range at $date", lunar.month in 1..12)
                assertTrue("day out of range at $date", lunar.day in 1..30)
                if (date.isAfter(firstDate)) {
                    val advanced = (lunar.day == previous.day + 1) || lunar.day == 1
                    assertTrue("non-contiguous at $date: $previous -> $lunar", advanced)
                }
                previous = lunar
            }
            date = date.plusDays(1)
        }
    }

    @Test
    fun `next lunar month day finds next lunar new year`() {
        val start = LocalDate.of(2026, 2, 17).toEpochDay()
        val next = nextLunarMonthDayEpochDay(start, 1, 1, leapOnly = false)
        assertEquals(LocalDate.of(2027, 2, 6).toEpochDay(), next)
        // 29-day lunar month fallback: ask for day 30 of a month that only has 29 days.
        val fallback = nextLunarMonthDayEpochDay(start, 1, 30, leapOnly = false)
        val lunar = solarToLunarDate(LocalDate.ofEpochDay(fallback!!))!!
        assertEquals(1, lunar.month)
        assertTrue(lunar.day == 29 || lunar.day == 30)
    }

    @Test
    fun `cell labels show month name on day 1 and day name otherwise`() {
        assertEquals("正月", lunarCellLabel(LunarDate(2024, 1, 1, false)))
        assertEquals("初二", lunarCellLabel(LunarDate(2024, 1, 2, false)))
        assertEquals("十五", lunarCellLabel(LunarDate(2024, 8, 15, false)))
        assertEquals("三十", lunarCellLabel(LunarDate(2024, 1, 30, false)))
        assertEquals("腊月", lunarCellLabel(LunarDate(2024, 12, 1, false)))
        assertEquals("臘月", lunarCellLabel(LunarDate(2024, 12, 1, false), traditional = true))
        assertEquals("腊月", lunarMonthText(12, false))
        assertEquals("闰二月", lunarMonthText(2, true))
    }

    @Test
    fun `lunar locale helpers distinguish simplified traditional and other locales`() {
        assertTrue(isChineseLocale(Locale.SIMPLIFIED_CHINESE))
        assertTrue(isChineseLocale(Locale.TRADITIONAL_CHINESE))
        assertFalse(isChineseLocale(Locale.ENGLISH))
        assertFalse(isChineseLocale(null))

        assertTrue(isTraditionalChineseLocale(Locale("zh", "TW")))
        assertTrue(isTraditionalChineseLocale(Locale("zh", "HK")))
        assertTrue(isTraditionalChineseLocale(Locale.Builder().setLanguage("zh").setScript("Hant").build()))
        assertFalse(isTraditionalChineseLocale(Locale("zh", "CN")))
        assertFalse(isTraditionalChineseLocale(Locale.ENGLISH))
    }

    @Test
    fun `february 2024 spans two lunar months`() {
        val earlyFeb = solarToLunarDate(LocalDate.of(2024, 2, 1))!!
        val lateFeb = solarToLunarDate(LocalDate.of(2024, 2, 29))!!
        assertTrue(earlyFeb.month != lateFeb.month || earlyFeb.isLeapMonth != lateFeb.isLeapMonth)
    }

    @Test
    fun `2100 year end converts and beyond supported lunar year returns null`() {
        assertNotNull(solarToLunarDate(LocalDate.of(2100, 12, 31)))
        assertNull(solarToLunarDate(LocalDate.of(2102, 3, 1)))
    }
}
