package com.pocketweibo.data.repository

import android.content.Context
import com.pocketweibo.R
import com.pocketweibo.data.backup.BackupExportSelection
import com.pocketweibo.data.local.dao.CommentDao
import com.pocketweibo.data.local.dao.IdentityDao
import com.pocketweibo.data.local.dao.IdentityScheduleDao
import com.pocketweibo.data.local.dao.PostDao
import com.pocketweibo.data.local.dao.PostReminderDao
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.data.prefs.UiPreferences
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal suspend fun exportAllDataMarkdown(
    context: android.content.Context,
    identityDao: IdentityDao,
    postDao: PostDao,
    commentDao: CommentDao,
    postReminderDao: PostReminderDao,
    identityScheduleDao: IdentityScheduleDao,
    selection: BackupExportSelection = BackupExportSelection.All,
): String {
        val identities = if (selection.identities) identityDao.getAllIdentities().first() else emptyList()
        val posts = if (selection.posts) postDao.getAllPosts().first() else emptyList()
        val comments = if (selection.comments) commentDao.listAllForBackup() else emptyList()
        val identityNames = identityDao.getAllIdentities().first().associate { it.id to it.name }
        val r = context.resources
        val timeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        val sb = StringBuilder()
        sb.appendLine("# ${r.getString(R.string.md_backup_title)}")
        sb.appendLine()

        if (selection.identities) {
            sb.appendLine("## ${r.getString(R.string.md_section_identities)}")
            sb.appendLine()
            identities.forEach { identity ->
                sb.appendLine("### ${identity.name}")
                sb.appendLine("- ${r.getString(R.string.md_field_nationality)}: ${identity.nationality}")
                sb.appendLine("- ${r.getString(R.string.md_field_gender)}: ${identity.gender}")
                sb.appendLine("- ${r.getString(R.string.md_field_occupation)}: ${identity.occupation}")
                sb.appendLine("- ${r.getString(R.string.md_field_motto)}: ${identity.motto}")
                sb.appendLine("- ${r.getString(R.string.md_field_work)}: ${identity.famousWork}")
                sb.appendLine("- ${r.getString(R.string.md_field_bio)}: ${identity.bio}")
                sb.appendLine()
            }
        }

        if (selection.posts) {
            sb.appendLine("## ${r.getString(R.string.md_section_posts)}")
            sb.appendLine()
            posts.forEach { post ->
                val identity = post.identityId?.let { id -> identities.find { it.id == id } }
                val author = identity?.name
                    ?: if (post.identityId == null) r.getString(R.string.deleted_identity_label)
                    else r.getString(R.string.md_unknown_author)
                sb.appendLine("### ${r.getString(R.string.md_post_heading, author)}")
                sb.appendLine()
                sb.appendLine(post.content)
                sb.appendLine()
                val attachmentCount = PostAttachmentStorage.parseStoredPaths(post.imageUris).size
                if (attachmentCount > 0) {
                    sb.appendLine("- ${r.getString(R.string.md_field_attachments)}: $attachmentCount")
                }
                if (post.audioPath.isNotBlank()) {
                    sb.appendLine("- ${r.getString(R.string.md_field_voice_attachment)}")
                }
                sb.appendLine("- ${r.getString(R.string.md_field_likes)}: ${post.likeCount}")
                sb.appendLine("- ${r.getString(R.string.md_field_comments)}: ${post.commentCount}")
                sb.appendLine(
                    "- ${r.getString(R.string.md_field_posted_at)}: ${timeFmt.format(Date(post.createdAt))}"
                )
                if (selection.comments) {
                    val postComments = comments.filter { it.postId == post.id }.sortedBy { it.createdAt }
                    if (postComments.isNotEmpty()) {
                        sb.appendLine()
                        sb.appendLine("#### ${r.getString(R.string.md_section_comments)}")
                        sb.appendLine()
                        postComments.forEach { c ->
                            val name = c.identityId?.let { identityNames[it] }
                                ?: r.getString(R.string.md_unknown_author)
                            sb.appendLine("- $name: ${c.content}")
                        }
                    }
                }
                sb.appendLine()
                sb.appendLine("---")
                sb.appendLine()
            }
        } else if (selection.comments) {
            sb.appendLine("## ${r.getString(R.string.md_section_comments)}")
            sb.appendLine()
            comments.sortedBy { it.createdAt }.forEach { c ->
                val name = c.identityId?.let { identityNames[it] }
                    ?: r.getString(R.string.md_unknown_author)
                sb.appendLine("- $name: ${c.content}")
            }
            sb.appendLine()
        }

        if (selection.reminders) {
            val reminders = postReminderDao.listAll()
            val schedules = identityScheduleDao.listAll()
            sb.appendLine("## ${r.getString(R.string.md_section_reminders)}")
            sb.appendLine()
            reminders.forEach { reminder ->
                sb.appendLine(
                    "- " + r.getString(
                        R.string.md_reminder_line,
                        reminder.postId,
                        timeFmt.format(Date(reminder.fireAtMillis)),
                        reminder.repeatRule
                    )
                )
            }
            schedules.forEach { schedule ->
                sb.appendLine(
                    "- " + r.getString(
                        R.string.md_schedule_line,
                        identityNames[schedule.identityId] ?: r.getString(R.string.md_unknown_author),
                        "%02d:%02d".format(schedule.hour, schedule.minute)
                    )
                )
            }
            if (reminders.isEmpty() && schedules.isEmpty()) {
                sb.appendLine("- ${r.getString(R.string.md_field_none)}")
            }
            sb.appendLine()
        }

        if (selection.settings) {
            val config = UiPreferences.readUiConfig(context)
            val style = config.uiStyle
            sb.appendLine("## ${r.getString(R.string.md_section_settings)}")
            sb.appendLine()
            sb.appendLine("- ${r.getString(R.string.md_setting_theme)}: ${config.themeId}")
            sb.appendLine("- ${r.getString(R.string.md_setting_appearance)}: ${config.appearanceMode}")
            sb.appendLine("- ${r.getString(R.string.md_setting_ui_font)}: ${config.uiFontScalePercent}%")
            sb.appendLine("- ${r.getString(R.string.md_setting_post_font)}: ${config.postFontScalePercent}%")
            sb.appendLine("- ${r.getString(R.string.md_setting_language)}: ${config.languageCode}")
            sb.appendLine(
                "- ${r.getString(R.string.md_setting_surfaces)}: " +
                    "${style.surface.postList.storageValue} / " +
                    "${style.surface.postDetail.storageValue} / " +
                    "${style.surface.comment.storageValue}"
            )
            sb.appendLine(
                "- ${r.getString(R.string.md_setting_tabs)}: " +
                    "photo=${style.chrome.showPhotoTab}, discover=${style.chrome.showDiscoverTab}"
            )
            sb.appendLine(
                "- ${r.getString(R.string.md_setting_export)}: " +
                    "${config.exportPngResolution}px, ${config.exportTimeFormat}"
            )
            sb.appendLine("- ${r.getString(R.string.md_setting_full_backup)}")
            sb.appendLine()
        }

        return sb.toString()
    }

