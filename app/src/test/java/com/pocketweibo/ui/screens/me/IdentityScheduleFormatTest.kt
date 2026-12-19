package com.pocketweibo.ui.screens.me

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.R
import com.pocketweibo.data.local.entity.IdentityEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Repeat-day storage/selection rules for the redesigned automatic identity switch editor. */
class IdentityScheduleFormatTest {

    @Test
    fun blankDaysMeanEveryDay() {
        assertEquals(ALL_SCHEDULE_DAYS, parseScheduleDays(""))
        assertEquals(ALL_SCHEDULE_DAYS, parseScheduleDays("   "))
    }

    @Test
    fun parsesStoredCsvIgnoringWhitespaceAndInvalidValues() {
        assertEquals(setOf(1, 2, 3, 4, 5), parseScheduleDays("1, 2, 3, 4, 5"))
        assertEquals(setOf(6, 7), parseScheduleDays("6,7"))
        assertEquals(setOf(2, 4), parseScheduleDays("0,2,4,9,abc"))
    }

    @Test
    fun unparseableDaysFallBackToEveryDayInsteadOfNothing() {
        assertEquals(ALL_SCHEDULE_DAYS, parseScheduleDays("0,9,abc"))
    }

    @Test
    fun allSevenDaysEncodeToCanonicalBlank() {
        assertEquals("", encodeScheduleDays(ALL_SCHEDULE_DAYS))
        assertEquals("", encodeScheduleDays(emptySet()))
        assertEquals("1,2,3,4,5", encodeScheduleDays(setOf(5, 3, 1, 4, 2)))
        assertEquals("6,7", encodeScheduleDays(setOf(7, 6)))
    }

    @Test
    fun roundTripPreservesPresetsAndCustomDays() {
        val stored = listOf("", "1,2,3,4,5", "6,7", "1,3,5")
        stored.forEach { csv ->
            assertEquals(csv, encodeScheduleDays(parseScheduleDays(csv)))
        }
    }

    @Test
    fun togglingDayAddsRemovesAndKeepsAtLeastOneDay() {
        assertEquals(setOf(1, 3), toggleScheduleDay(setOf(1), 3))
        assertEquals(setOf(3), toggleScheduleDay(setOf(1, 3), 1))
        assertEquals(setOf(1), toggleScheduleDay(setOf(1), 1))
        assertEquals(setOf(1), toggleScheduleDay(setOf(1), 99))
    }

    @Test
    fun pickerSearchMatchesNameRegionOrOccupationIgnoringCase() {
        val people = listOf(
            IdentityEntity(id = 1, name = "Su Shi", nationality = "China", occupation = "Poet"),
            IdentityEntity(id = 2, name = "Marie Curie", nationality = "Poland", occupation = "Physicist"),
            IdentityEntity(id = 3, name = "Wang Yangming", nationality = "China", occupation = "Philosopher")
        )
        assertEquals(people, filterScheduleIdentities(people, "  "))
        assertEquals(listOf(1L), filterScheduleIdentities(people, "su shi").map { it.id })
        assertEquals(listOf(2L), filterScheduleIdentities(people, "physicist").map { it.id })
        assertEquals(listOf(1L, 3L), filterScheduleIdentities(people, "CHINA").map { it.id })
        assertTrue(filterScheduleIdentities(people, "no such identity").isEmpty())
    }

    @Test
    fun identityMetaLineJoinsAvailableFieldsOnly() {
        assertEquals("China · Poet", identityMetaLine(IdentityEntity(name = "A", nationality = "China", occupation = "Poet")))
        assertEquals("Poet", identityMetaLine(IdentityEntity(name = "A", occupation = "Poet")))
        assertEquals("", identityMetaLine(IdentityEntity(name = "A")))
    }
}

/** Human repeat summaries shown on schedule cards and in the editor. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class IdentityScheduleFormattingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun presetsUseTheirLocalizedNames() {
        assertEquals(context.getString(R.string.schedule_every_day), formatScheduleDays(context, ""))
        assertEquals(context.getString(R.string.schedule_label_weekdays), formatScheduleDays(context, "1,2,3,4,5"))
        assertEquals(context.getString(R.string.schedule_label_weekends), formatScheduleDays(context, "6,7"))
    }

    @Test
    fun customDaysAreSortedAndJoinedWithLocalizedSeparator() {
        val separator = context.getString(R.string.schedule_days_separator)
        val expected = context.getString(R.string.schedule_day_tue) + separator +
            context.getString(R.string.schedule_day_sun)
        assertEquals(expected, formatScheduleDays(context, "7,2"))
    }

    @Test
    fun everyDayAsAllSevenIsSummarizedAsEveryDay() {
        assertEquals(
            context.getString(R.string.schedule_every_day),
            formatScheduleDays(context, "1,2,3,4,5,6,7")
        )
    }
}
