package com.pocketweibo.ui.screens.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSearchDateRangePickerTest {
    @Test fun rangeDayRole_classifiesEndpointsSingleAndMiddleDays() {
        val start = 100L
        val end = 104L
        assertEquals(RangeDayRole.NONE, rangeDayRole(102, null, null))
        assertEquals(RangeDayRole.START, rangeDayRole(100, start, null))
        assertEquals(RangeDayRole.NONE, rangeDayRole(101, start, null))
        assertEquals(RangeDayRole.SINGLE, rangeDayRole(100, start, start))
        assertEquals(RangeDayRole.START, rangeDayRole(100, start, end))
        assertEquals(RangeDayRole.IN_RANGE, rangeDayRole(102, start, end))
        assertEquals(RangeDayRole.END, rangeDayRole(104, start, end))
        assertEquals(RangeDayRole.NONE, rangeDayRole(105, start, end))
        assertEquals(RangeDayRole.START, rangeDayRole(100, end, start))
        assertEquals(RangeDayRole.END, rangeDayRole(104, end, start))
    }

    @Test fun clampSearchMonthIndex_keepsPastAndCurrentMonthOnly() {
        assertEquals(
            2026 * 12 + 10,
            clampSearchMonthIndex(2026, 12, maxYear = 2026, maxMonth = 11)
        )
        assertEquals(
            2026 * 12 + 10,
            clampSearchMonthIndex(2026, 11, maxYear = 2026, maxMonth = 11)
        )
        assertEquals(
            2016 * 12 + 11,
            clampSearchMonthIndex(2016, 12, maxYear = 2026, maxMonth = 11)
        )
        assertEquals(
            SEARCH_FILTER_MIN_YEAR * 12,
            clampSearchMonthIndex(1800, 1, maxYear = 2026, maxMonth = 11)
        )
    }
}
