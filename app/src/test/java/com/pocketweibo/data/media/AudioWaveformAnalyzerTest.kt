package com.pocketweibo.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioWaveformAnalyzerTest {

    @Test
    fun waveformAppearsOnlyAboveTenSeconds() {
        assertFalse(shouldShowAudioWaveform(0L))
        assertFalse(shouldShowAudioWaveform(10_000L))
        assertTrue(shouldShowAudioWaveform(10_001L))
        assertTrue(shouldShowAudioWaveform(120_000L))
    }

    @Test
    fun audioClockFormatsMinutesAndHours() {
        assertEquals("0:00", formatAudioClock(0L))
        assertEquals("0:05", formatAudioClock(5_000L))
        assertEquals("0:59", formatAudioClock(59_999L))
        assertEquals("1:00", formatAudioClock(60_000L))
        assertEquals("2:05", formatAudioClock(125_000L))
        assertEquals("1:01:01", formatAudioClock(3_661_000L))
        assertEquals("0:00", formatAudioClock(-500L))
    }

    @Test
    fun barsNormalizePeaksWithMinimumHeight() {
        val buckets = listOf(0.1f, 0.4f, 0.2f, 0.8f)
        val bars = waveformBarsFromBuckets(buckets, barCount = 2)
        assertEquals(2, bars.size)
        assertEquals(1f, bars.maxOrNull()!!, 0.0001f)
        assertTrue(bars.all { it in AUDIO_WAVEFORM_MIN_BAR_AMPLITUDE..1f })
        assertTrue(bars[0] < bars[1])
    }

    @Test
    fun silenceFallsBackToMinimumBarsAndEmptyInputStaysEmpty() {
        val silent = waveformBarsFromBuckets(listOf(0f, 0f, 0f), barCount = 4)
        assertEquals(4, silent.size)
        assertTrue(silent.all { it == AUDIO_WAVEFORM_MIN_BAR_AMPLITUDE })
        assertTrue(waveformBarsFromBuckets(emptyList(), barCount = 4).isEmpty())
        assertTrue(waveformBarsFromBuckets(listOf(1f), barCount = 0).isEmpty())
    }
}
