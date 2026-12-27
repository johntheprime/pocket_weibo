package com.pocketweibo.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioPlaybackSpeedTest {

    @Test
    fun speedsCycleThroughAllOfferedRatesBackToNormal() {
        assertEquals(1.5f, nextAudioPlaybackSpeed(1f), 0f)
        assertEquals(2f, nextAudioPlaybackSpeed(1.5f), 0f)
        assertEquals(3f, nextAudioPlaybackSpeed(2f), 0f)
        assertEquals(1f, nextAudioPlaybackSpeed(3f), 0f)
    }

    @Test
    fun unknownSpeedFallsBackToFirstRate() {
        assertEquals(1f, nextAudioPlaybackSpeed(0.75f), 0f)
        assertEquals(1f, nextAudioPlaybackSpeed(2f, emptyList()), 0f)
    }

    @Test
    fun labelsDropTrailingDecimals() {
        assertEquals("1x", audioPlaybackSpeedLabel(1f))
        assertEquals("1.5x", audioPlaybackSpeedLabel(1.5f))
        assertEquals("2x", audioPlaybackSpeedLabel(2f))
        assertEquals("3x", audioPlaybackSpeedLabel(3f))
    }
}
