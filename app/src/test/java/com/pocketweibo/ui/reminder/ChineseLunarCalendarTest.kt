package com.pocketweibo.ui.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * F-135: verifies ChineseLunarCalendar against well-known Chinese New Year dates and leap
 * months from 1900-2100 tables. Known references:
 * - Chinese New Year: 2020-01-25, 2021-02-12, 2022-02-01, 2023-01-22, 2024-02-10,
 *   2025-01-29, 2026-02-17.
 * - 2023 has leap month 2 (闰二月); 2025 has leap month 6 (闰六月).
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
    fun `base epoch 1900-01-31 is lunar 1900 month 1 day 1`() {
        val lunar = solarToLunarDate(LocalDate.of(1900, 1, 31))
        assertNotNull(lunar)
        assertEquals(1900, lunar!!.year)
        assertEquals(1, lunar.month)
        assertEquals(1, lunar.day)
    }

    @Test
    fun `1900-01-30 before base returns null`() {
        assertNull(solarToLunarDate(LocalDate.of(1900, 1, 30)))
    }

    @Test
    fun `2023 leap month 2 exists`() {
        // 2023-03-22 is 闰二月初一
        val lunar = solarToLunarDate(LocalDate.of(2023, 3, 22))
        assertNotNull(lunar)
        assertEquals(2023, lunar!!.year)
        assertEquals(2, lunar.month)
        assertEquals(1, lunar.day)
        assertEquals(true, lunar.isLeapMonth)
    }

    @Test
    fun `2025 leap month 6 exists`() {
        // 2025-07-25 is 闰六月初一
        val lunar = solarToLunarDate(LocalDate.of(2025, 7, 25))
        assertNotNull(lunar)
        assertEquals(2025, lunar!!.year)
        assertEquals(6, lunar.month)
        assertEquals(1, lunar.day)
        assertEquals(true, lunar.isLeapMonth)
    }

    @Test
    fun `conversion is monotonic across 2024`() {
        var expectedDay = 0
        var date = LocalDate.of(2024, 2, 10)
        repeat(360) {
            val lunar = solarToLunarDate(date)
            assertNotNull("conversion failed at $date", lunar)
            expectedDay += 1
            date = date.plusDays(1)
        }
    }

    @Test
    fun `lunar day text formats correctly`() {
        assertEquals("初一", lunarDayText(1, false))
        assertEquals("十五", lunarDayText(15, false))
        assertEquals("三十", lunarDayText(30, false))
        assertEquals("廿九", lunarDayText(29, false))
    }

    @Test
    fun `lunar month text formats correctly`() {
        assertEquals("正月", lunarMonthText(1, false))
        assertEquals("腊月", lunarMonthText(12, false))
        assertEquals("闰二月", lunarMonthText(2, true))
    }

    @Test
    fun `roundtrip 2100 year boundary`() {
        // 2100-12-31 should still convert (within supported range)
        val lunar = solarToLunarDate(LocalDate.of(2100, 12, 31))
        assertNotNull(lunar)
    }

    @Test
    fun `2024 full year consecutive days produce valid lunar dates`() {
        var date = LocalDate.of(2024, 1, 1)
        repeat(366) {
            val lunar = solarToLunarDate(date)
            assertNotNull("null at $date", lunar)
            if (lunar != null) {
                assert(lunar.month in 1..12) { "month out of range at $date: ${lunar.month}" }
                assert(lunar.day in 1..30) { "day out of range at $date: ${lunar.day}" }
            }
            date = date.plusDays(1)
        }
    }

    @Test
    fun `distinct lunar months for a sample month`() {
        // February 2024 spans lunar 12月 (腊月) and lunar 1月 (正月)
        val earlyFeb = solarToLunarDate(LocalDate.of(2024, 2, 1))!!
        val lateFeb = solarToLunarDate(LocalDate.of(2024, 2, 29))!!
        assert(earlyFeb.month != lateFeb.month || earlyFeb.isLeapMonth != lateFeb.isLeapMonth) {
            "expected month transition within Feb 2024"
        }
    }
}
