package com.pocketweibo.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Recorder timer formatting used by the redesigned voice comment bar. */
class CommentVoiceFormatTest {

    @Test
    fun formatsSecondsAsMinutesAndPaddedSeconds() {
        assertEquals("0:00", formatCommentRecordingElapsed(0))
        assertEquals("0:07", formatCommentRecordingElapsed(7))
        assertEquals("0:59", formatCommentRecordingElapsed(59))
    }

    @Test
    fun rollsOverMinutesAndCapsDisplayedLength() {
        assertEquals("1:00", formatCommentRecordingElapsed(60))
        assertEquals("1:15", formatCommentRecordingElapsed(75))
        assertEquals("2:00", formatCommentRecordingElapsed(120))
    }

    @Test
    fun negativeValuesAreClampedToZero() {
        assertEquals("0:00", formatCommentRecordingElapsed(-3))
    }
}
