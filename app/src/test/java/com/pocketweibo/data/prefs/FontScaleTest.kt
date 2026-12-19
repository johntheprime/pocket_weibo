package com.pocketweibo.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Test

class FontScaleTest {

    @Test
    fun continuousRangeIncludesDefaultAndLimits() {
        assertEquals(75, FontScale.MIN)
        assertEquals(100, FontScale.DEFAULT)
        assertEquals(160, FontScale.MAX)
    }

    @Test
    fun normalizeKeepsEveryPercentInsideRange() {
        assertEquals(FontScale.DEFAULT, FontScale.normalize(null))
        assertEquals(75, FontScale.normalize(FontScale.MIN))
        assertEquals(92, FontScale.normalize(92))
        assertEquals(108, FontScale.normalize(108))
        assertEquals(131, FontScale.normalize(131))
        assertEquals(160, FontScale.normalize(160))
    }

    @Test
    fun normalizeClampsOutOfRangeValues() {
        assertEquals(160, FontScale.normalize(999))
        assertEquals(75, FontScale.normalize(-10))
    }
}
