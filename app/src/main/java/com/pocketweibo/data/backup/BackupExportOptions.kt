package com.pocketweibo.data.backup

/** F-111: file format for user data export (Markdown is a format, not a content type). */
enum class BackupExportFormat(val extension: String, val mimeType: String) {
    ZIP("zip", "application/zip"),
    JSON("json", "application/json"),
    MARKDOWN("md", "text/markdown"),
}

/** F-111: independent combination of content sections and format for Settings → Export. */
data class BackupExportSelection(
    val posts: Boolean = true,
    val comments: Boolean = true,
    val identities: Boolean = true,
    val reminders: Boolean = true,
    val settings: Boolean = true,
) {
    val isAll: Boolean
        get() = posts && comments && identities && reminders && settings

    val isEmpty: Boolean
        get() = !posts && !comments && !identities && !reminders && !settings

    fun includedSections(): List<String> = buildList {
        if (identities) add("identities")
        if (posts) add("posts")
        if (comments) add("comments")
        if (reminders) {
            add("reminders")
            add("schedules")
            add("reminderFirings")
        }
        if (settings) add("settings")
    }

    companion object {
        val All = BackupExportSelection()
    }
}
