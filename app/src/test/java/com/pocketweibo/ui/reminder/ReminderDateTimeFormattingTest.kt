package com.pocketweibo.ui.reminder

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.R
import com.pocketweibo.ui.util.formatReminderFireAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/** Robolectric sanity checks for the Android date/time formatting used by the reminder picker. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class ReminderDateTimeFormattingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun monthLabelIncludesYearAndFormattingDoesNotThrow() {
        val label = formatReminderMonth(context, 2026, 12)
        assertTrue(label.isNotBlank())
        assertTrue("month label should include the year: $label", label.contains("2026"))
    }

    @Test
    fun dateLabelHonoursYearToggle() {
        val millis = LocalDate.of(2027, 1, 5)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        assertTrue(formatReminderDate(context, millis, includeYear = true).contains("2027"))
        assertTrue(formatReminderDate(context, millis, includeYear = false).isNotBlank())
    }

    @Test
    fun weekdayHeadersFollowLocaleFirstDayOfWeek() {
        val mondayFirst = reminderWeekdayHeaders(context, DayOfWeek.MONDAY)
        val sundayFirst = reminderWeekdayHeaders(context, DayOfWeek.SUNDAY)
        assertEquals(7, mondayFirst.size)
        assertEquals(7, sundayFirst.size)
        assertTrue(mondayFirst.all { it.isNotBlank() })
        assertEquals(mondayFirst, sundayFirst.drop(1) + sundayFirst.first())
    }

    @Test
    fun reminderFireAtIncludesYearOnlyWhenRequested() {
        val millis = LocalDate.of(2027, 1, 5)
            .atTime(9, 30)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val withoutYear = context.resources.formatReminderFireAt(millis, includeYear = false)
        val withYear = context.resources.formatReminderFireAt(millis, includeYear = true)
        assertFalse("default reminder time should omit the year: $withoutYear", withoutYear.contains("2027"))
        assertTrue("year-qualified reminder time should include 2027: $withYear", withYear.contains("2027"))
    }

    @Test
    fun upcomingOccurrencesStringEndsWithContinuationEllipsis() {
        val text = context.getString(
            R.string.post_detail_reminder_row_upcoming,
            "Dec 28, 09:00",
            "Dec 29, 09:00"
        )
        assertTrue(text.contains("Dec 28, 09:00"))
        assertTrue(text.contains("Dec 29, 09:00"))
        assertTrue("upcoming occurrences should signal infinite continuation: $text", text.trimEnd().endsWith("…"))
    }

    @Test
    fun clockIncludesHoursAndMinutes() {
        val text = formatReminderClock(context, 9, 5)
        assertTrue(text.contains("9"))
        assertTrue("clock should keep the minute: $text", text.contains("05") || text.contains("5"))
    }
}
