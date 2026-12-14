package com.pocketweibo.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Test

class OrientationModeTest {

    @Test
    fun validModesAreKept() {
        assertEquals(UiPreferences.ORIENTATION_PORTRAIT, UiPreferences.normalizeOrientationMode("portrait"))
        assertEquals(UiPreferences.ORIENTATION_LANDSCAPE, UiPreferences.normalizeOrientationMode("landscape"))
        assertEquals(UiPreferences.ORIENTATION_SYSTEM, UiPreferences.normalizeOrientationMode("system"))
    }

    @Test
    fun unknownOrMissingModeFallsBackToSystem() {
        assertEquals(UiPreferences.ORIENTATION_SYSTEM, UiPreferences.normalizeOrientationMode(null))
        assertEquals(UiPreferences.ORIENTATION_SYSTEM, UiPreferences.normalizeOrientationMode(""))
        assertEquals(UiPreferences.ORIENTATION_SYSTEM, UiPreferences.normalizeOrientationMode("sideways"))
    }
}
