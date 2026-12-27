package com.pocketweibo.ui.screens.me

/**
 * Pure outer-list index calculation for the Me page's pending-reminder section.
 *
 * Flat outer `LazyColumn` order: profile (0), optional identity info, stats,
 * reminder section header (if reminders exist), then one item per reminder row.
 */
internal fun pendingReminderRowScrollIndex(
    targetReminderId: Long?,
    hasIdentityInfo: Boolean,
    pendingReminderIds: List<Long>
): Int {
    val statsIndex = if (hasIdentityInfo) 2 else 1
    if (pendingReminderIds.isEmpty()) return statsIndex
    val headerIndex = statsIndex + 1
    if (targetReminderId == null) return headerIndex
    val position = pendingReminderIds.indexOf(targetReminderId)
    return if (position >= 0) headerIndex + 1 + position else headerIndex
}
