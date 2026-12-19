package com.pocketweibo.data.prefs

/**
 * F-107: continuous font-size percentage stored in UiPreferences' DataStore.
 * Values are whole percentages from [MIN] to [MAX] (previously snapped to four discrete steps);
 * legacy stored percentages remain valid as-is.
 */
object FontScale {
    const val MIN = 75
    const val MAX = 160
    const val DEFAULT = 100

    /** Clamps any stored/legacy/invalid percentage into the continuous supported range. */
    fun normalize(percent: Int?): Int = (percent ?: DEFAULT).coerceIn(MIN, MAX)
}
