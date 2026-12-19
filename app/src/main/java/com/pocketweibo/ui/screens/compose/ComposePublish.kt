package com.pocketweibo.ui.screens.compose

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.pocketweibo.R
import com.pocketweibo.data.repository.WeiboRepository
import com.pocketweibo.ui.reminder.isReminderFireTimeValid
import java.io.File

internal fun openComposeExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= 31) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

internal fun openComposeAppDetailsSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    )
}

/** Inserts the post, applies an attached reminder, clears the draft and reports the new post id. */
internal suspend fun publishComposePost(
    repository: WeiboRepository,
    context: Context,
    identityId: Long,
    text: String,
    filesToSend: List<File>,
    reminderSpec: Pair<Long, String>?,
    onRequestNotificationPermission: (postId: Long, fireAt: Long, rule: String) -> Unit,
    onPublished: (Long) -> Unit
) {
    val newPostId = repository.insertPostWithPreparedGallery(
        identityId = identityId,
        content = text,
        preparedFiles = filesToSend
    )
    if (reminderSpec != null) {
        val (fireAt, rule) = reminderSpec
        if (!isReminderFireTimeValid(fireAt, System.currentTimeMillis())) {
            Toast.makeText(
                context,
                context.getString(R.string.post_detail_remind_time_past),
                Toast.LENGTH_SHORT
            ).show()
        } else if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            onRequestNotificationPermission(newPostId, fireAt, rule)
        } else {
            repository.schedulePostReminder(newPostId, fireAt, rule)
            Toast.makeText(
                context,
                context.getString(R.string.reminder_scheduled_toast),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    repository.clearDraft()
    onPublished(newPostId)
}
