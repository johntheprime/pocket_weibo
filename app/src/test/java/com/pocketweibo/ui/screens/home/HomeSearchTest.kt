package com.pocketweibo.ui.screens.home

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HomeSearchTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private fun at(y: Int, m: Int, d: Int, h: Int = 12) =
        LocalDateTime.of(y, m, d, h, 0).atZone(zone).toInstant().toEpochMilli()
    private val now = at(2026, 11, 27, 21)

    @Test fun allHasNoBounds() = assertNull(SearchDateRange.All.bounds(now, zone))

    @Test fun last7DaysIncludesToday_andSixDaysBack() {
        val xs = listOf(at(2026, 11, 21, 0), at(2026, 11, 20, 23), at(2026, 11, 27, 22))
        assertEquals(listOf(xs[0], xs[2]), xs.filterByDateRange(SearchDateRange.Last7Days, { it }, now, zone))
    }

    @Test fun customIsInclusive_andOrderInsensitive() {
        val r = SearchDateRange.Custom(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 1))
        val xs = listOf(at(2026, 11, 1, 0), at(2026, 11, 10, 23), at(2026, 11, 11, 0), at(2026, 10, 31, 23))
        assertEquals(xs.take(2), xs.filterByDateRange(r, { it }, now, zone))
    }

    @Test fun cursorAtEnd_movesCursorToAppendPosition() {
        val s = HomeSearchState(text = TextFieldValue("苏轼|李白", selection = TextRange(0))).cursorAtEnd()
        assertEquals(TextRange(5), s.text.selection)
    }

    @Test fun activeWhenQueryOrRangeSet() {
        assertFalse(HomeSearchState().isActive)
        assertTrue(HomeSearchState(text = TextFieldValue(" a ")).isActive)
        assertTrue(HomeSearchState(range = SearchDateRange.Last7Days).isActive)
    }

    @Test fun close_hidesBarButKeepsQueryAndRange() {
        val s = HomeSearchState(
            open = true,
            text = TextFieldValue("苏轼"),
            range = SearchDateRange.Last7Days
        ).close()
        assertFalse(s.open)
        assertEquals("苏轼", s.query)
        assertEquals(SearchDateRange.Last7Days, s.range)
        assertTrue(s.isActive)
    }

    @Test fun clearText_emptiesOnlyTheQuery() {
        val s = HomeSearchState(
            open = true,
            text = TextFieldValue("苏轼"),
            range = SearchDateRange.Last7Days
        ).clearText()
        assertTrue(s.open)
        assertEquals("", s.query)
        assertEquals(SearchDateRange.Last7Days, s.range)
        assertTrue(s.isActive)
    }

    @Test fun rangeDraft_selectsStartThenEnd_andStartsOverAfterComplete() {
        val a = LocalDate.of(2026, 11, 10)
        val b = LocalDate.of(2026, 11, 20)
        val c = LocalDate.of(2026, 11, 15)
        val first = SearchRangeDraft().tap(a)
        assertEquals(a, first.startDay)
        assertNull(first.endDay)
        val completed = first.tap(b)
        assertEquals(SearchDateRange.Custom(a, b), completed.toRange())
        val restarted = completed.tap(c)
        assertEquals(c, restarted.startDay)
        assertNull(restarted.endDay)
        assertEquals(SearchDateRange.Custom(c, c), restarted.toRange())
    }

    @Test fun rangeDraft_swapsBackwardsSecondTap_andSingleTapIsOneDay() {
        val later = LocalDate.of(2026, 11, 20)
        val earlier = LocalDate.of(2026, 11, 5)
        val completed = SearchRangeDraft().tap(later).tap(earlier)
        assertEquals(SearchDateRange.Custom(earlier, later), completed.toRange())
        val single = SearchRangeDraft().tap(later)
        assertEquals(SearchDateRange.Custom(later, later), single.toRange())
        assertNull(SearchRangeDraft().toRange())
    }
}
