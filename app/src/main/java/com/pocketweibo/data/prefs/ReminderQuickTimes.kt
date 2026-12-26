package com.pocketweibo.data.prefs

/** F-140: user-configurable absolute quick reminder times (evening today, morning tomorrow). */
data class ReminderQuickTimes(
    val eveningHour: Int = 20,
    val eveningMinute: Int = 0,
    val morningHour: Int = 9,
    val morningMinute: Int = 0,
) {
    companion object {
        val Default = ReminderQuickTimes()
    }
}
