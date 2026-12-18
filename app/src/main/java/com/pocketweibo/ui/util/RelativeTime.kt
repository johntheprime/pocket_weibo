package com.pocketweibo.ui.util

import android.content.res.Resources
import com.pocketweibo.R
import com.pocketweibo.data.export.ExportTimeFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RelativeTimePreset {
    FeedCard,
    MessageList,
    PostDetail,
    CommentSheet,
}

private fun Resources.appLocale(): Locale = configuration.locales[0] ?: Locale.getDefault()

fun Resources.formatRelativeTime(timestamp: Long, preset: RelativeTimePreset): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val sec = diff / 1000
    val min = sec / 60
    val h = min / 60
    val d = h / 24
    return when (preset) {
        RelativeTimePreset.FeedCard -> when {
            sec < 60 -> getString(R.string.time_just_now)
            min < 60 -> getString(R.string.time_minutes_ago, min.toInt())
            h < 12 -> getString(R.string.time_hours_ago, h.toInt())
            else -> SimpleDateFormat(getString(R.string.time_full_format), appLocale()).format(Date(timestamp))
        }
        RelativeTimePreset.MessageList -> when {
            min < 1 -> getString(R.string.time_just_now)
            min < 60 -> getString(R.string.time_minutes_ago, min.toInt())
            h < 24 -> getString(R.string.time_hours_ago, h.toInt())
            d < 7 -> getString(R.string.time_days_ago, d.toInt())
            else -> SimpleDateFormat(getString(R.string.time_message_list_past), appLocale()).format(Date(timestamp))
        }
        RelativeTimePreset.PostDetail -> when {
            sec < 60 -> getString(R.string.time_just_now)
            min < 60 -> getString(R.string.time_minutes_ago, min.toInt())
            h < 24 -> getString(R.string.time_hours_ago, h.toInt())
            d < 7 -> getString(R.string.time_days_ago, d.toInt())
            else -> SimpleDateFormat(getString(R.string.time_full_format), appLocale()).format(Date(timestamp))
        }
        RelativeTimePreset.CommentSheet -> when {
            min < 1 -> getString(R.string.time_just_now)
            min < 60 -> getString(R.string.time_minutes_ago, min.toInt())
            h < 24 -> getString(R.string.time_hours_ago, h.toInt())
            d < 7 -> getString(R.string.time_days_ago, d.toInt())
            else -> SimpleDateFormat(getString(R.string.time_short_format), appLocale()).format(Date(timestamp))
        }
    }
}

/** Absolute date-time shown when a relative timestamp is tapped (follows app locale). */
fun Resources.formatExactTime(timestamp: Long): String =
    SimpleDateFormat(getString(R.string.time_full_format), appLocale()).format(Date(timestamp))

/**
 * F-091 / F-092: export timestamps omit the noisy weekday (e.g. Chinese “星期三”) and use a
 * calmer editorial format that follows the app locale. Returns an empty string when hidden.
 */
fun Resources.formatExportPostTime(
    timestamp: Long,
    format: ExportTimeFormat = ExportTimeFormat.FULL,
): String {
    val pattern = when (format) {
        ExportTimeFormat.FULL -> R.string.post_export_time_post_format
        ExportTimeFormat.DATE_ONLY -> R.string.post_export_time_date_format
        ExportTimeFormat.TIME_ONLY -> R.string.post_export_time_time_format
        ExportTimeFormat.HIDDEN -> return ""
    }
    return SimpleDateFormat(getString(pattern), appLocale()).format(Date(timestamp))
}

/** Comment timestamps are compact; older years fall back to the full date to avoid ambiguity. */
fun Resources.formatExportCommentTime(
    timestamp: Long,
    format: ExportTimeFormat = ExportTimeFormat.FULL,
): String {
    val pattern = when (format) {
        ExportTimeFormat.FULL -> {
            val commentYear = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
                .get(java.util.Calendar.YEAR)
            val nowYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            if (commentYear == nowYear) {
                R.string.post_export_time_comment_format
            } else {
                R.string.post_export_time_post_format
            }
        }
        ExportTimeFormat.DATE_ONLY -> R.string.post_export_time_date_format
        ExportTimeFormat.TIME_ONLY -> R.string.post_export_time_time_format
        ExportTimeFormat.HIDDEN -> return ""
    }
    return SimpleDateFormat(getString(pattern), appLocale()).format(Date(timestamp))
}

/** Absolute date-time for reminder toasts (follows app locale / [R.string.time_full_format]). */
fun Resources.formatReminderFireToastTime(fireAtMillis: Long): String =
    SimpleDateFormat(getString(R.string.time_full_format), appLocale()).format(Date(fireAtMillis))
