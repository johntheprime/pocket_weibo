package com.pocketweibo.ui.reminder

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.ui.util.formatTimeUntilFire
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Relative time hints shown for pending reminders in Me. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class ReminderTimeUntilFormattingTest {

    private val base: Context = ApplicationProvider.getApplicationContext()
    private val now = 1_800_000_000_000L
    private val minute = 60_000L
    private val hour = 60 * minute

    private fun resources(tag: String) = base.createConfigurationContext(
        Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
    ).resources

    @Test
    fun multiDayRemindersUseDaysInsteadOfHundredsOfHours() {
        val en = resources("en")
        assertEquals("In 10d 1h", en.formatTimeUntilFire(now + 241 * hour, now))
        assertEquals("In 1 day", en.formatTimeUntilFire(now + 24 * hour, now))
        assertEquals("In 2 days", en.formatTimeUntilFire(now + 48 * hour, now))
        assertEquals(
            "In 2d 5h",
            en.formatTimeUntilFire(now + 2 * 24 * hour + 5 * hour + 20 * minute, now)
        )

        val zh = resources("zh-CN")
        assertEquals("2 天后", zh.formatTimeUntilFire(now + 48 * hour, now))
        assertEquals("3 天 5 小时后", zh.formatTimeUntilFire(now + 3 * 24 * hour + 5 * hour, now))

        val tw = resources("zh-TW")
        assertEquals("2 天後", tw.formatTimeUntilFire(now + 48 * hour, now))
        assertEquals("3 天 5 時後", tw.formatTimeUntilFire(now + 3 * 24 * hour + 5 * hour, now))
    }

    @Test
    fun subDayRemindersKeepMinuteAndHourFormats() {
        val en = resources("en")
        assertEquals("Due now", en.formatTimeUntilFire(now, now))
        assertEquals("Under 1 minute", en.formatTimeUntilFire(now + 30_000L, now))
        assertEquals("In 5 minutes", en.formatTimeUntilFire(now + 5 * minute, now))
        assertEquals("In 1h", en.formatTimeUntilFire(now + hour, now))
        assertEquals(
            "23h 59m left",
            en.formatTimeUntilFire(now + 24 * hour - minute, now)
        )
    }
}
