package com.pocketweibo.data.repository

import android.content.Context
import android.net.Uri
import com.pocketweibo.R
import com.pocketweibo.data.backup.BackupExportSelection
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.local.dao.IdentityScheduleDao
import com.pocketweibo.data.local.dao.CommentDao
import com.pocketweibo.data.local.dao.IdentityDao
import com.pocketweibo.data.local.dao.PostDao
import com.pocketweibo.data.local.dao.PostReminderDao
import com.pocketweibo.data.local.dao.PostReminderFiringDao
import com.pocketweibo.data.local.dao.TopicDao
import com.pocketweibo.data.local.entity.PostReminderEntity
import com.pocketweibo.data.local.entity.PostReminderFiringEntity
import com.pocketweibo.data.media.CommentAttachmentStorage
import com.pocketweibo.data.media.IdentityAvatarStorage
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.data.media.ShareCache
import com.pocketweibo.data.prefs.UiConfigBackupCodec
import com.pocketweibo.data.prefs.UiPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

internal const val EXPORT_VERSION = 7
internal const val AUTO_BACKUP_VERSION = 6

internal class RepositoryBackupExporter(
    private val identityDao: IdentityDao,
    private val identityScheduleDao: IdentityScheduleDao,
    private val postDao: PostDao,
    private val commentDao: CommentDao,
    private val postReminderDao: PostReminderDao,
    private val postReminderFiringDao: PostReminderFiringDao,
    private val topicDao: TopicDao,
    private val context: Context,
) {
    suspend fun topicAliasesJson(): JSONArray = JSONArray().apply {
        for (row in topicDao.listAliases()) {
            put(JSONObject().apply {
                put("fromKey", row.fromKey)
                put("toKey", row.toKey)
            })
        }
    }

    suspend fun topicExclusionsJson(): JSONArray = JSONArray().apply {
        for (row in topicDao.listExclusions()) {
            put(JSONObject().apply {
                put("topicKey", row.topicKey)
                put("postId", row.postId)
            })
        }
    }

    fun reminderFiringsJson(rows: List<PostReminderFiringEntity>): JSONArray = JSONArray().apply {
        rows.forEach { row ->
            put(
                JSONObject().apply {
                    put("id", row.id)
                    put("postId", row.postId)
                    if (row.reminderId != null) put("reminderId", row.reminderId) else put("reminderId", JSONObject.NULL)
                    put("scheduledForMillis", row.scheduledForMillis)
                    put("firedAtMillis", row.firedAtMillis)
                    put("repeatRule", row.repeatRule)
                }
            )
        }
    }

    suspend fun exportAllData(
        selection: BackupExportSelection = BackupExportSelection.All
    ): String {
        val identities = if (selection.identities) identityDao.getAllIdentities().first() else emptyList()
        val posts = if (selection.posts) postDao.getAllPosts().first() else emptyList()
        val comments = if (selection.comments) commentDao.listAllForBackup() else emptyList()

        val json = JSONObject()

        if (selection.identities) {
            val identitiesArray = JSONArray()
            identities.forEach { identity ->
                val identityJson = JSONObject().apply {
                    put("id", identity.id)
                    put("name", identity.name)
                    put("avatarResName", identity.avatarResName)
                    identity.customAvatarUri?.takeIf { it.isNotBlank() }?.let { put("customAvatarUri", it) }
                    put("nationality", identity.nationality)
                    put("gender", identity.gender)
                    put("birthYear", identity.birthYear)
                    put("deathYear", identity.deathYear)
                    put("occupation", identity.occupation)
                    put("motto", identity.motto)
                    put("famousWork", identity.famousWork)
                    put("bio", identity.bio)
                    put("isActive", identity.isActive)
                }
                identitiesArray.put(identityJson)
            }
            json.put("identities", identitiesArray)
        }

        if (selection.posts) {
            val postsArray = JSONArray()
            posts.forEach { post ->
                val pj = JSONObject().apply {
                    put("id", post.id)
                    if (post.identityId != null) put("identityId", post.identityId) else put("identityId", JSONObject.NULL)
                    put("content", post.content)
                    put("imageUris", post.imageUris)
                    put("audioPath", post.audioPath)
                    put("extrasJson", post.extrasJson)
                    put("createdAt", post.createdAt)
                    put("likeCount", post.likeCount)
                    put("commentCount", post.commentCount)
                    put("isLiked", post.isLiked)
                    put("isPinned", post.isPinned)
                    if (post.todoDoneAt != null) put("todoDoneAt", post.todoDoneAt) else put("todoDoneAt", JSONObject.NULL)
                }
                postsArray.put(pj)
            }
            json.put("posts", postsArray)
        }

        if (selection.comments) {
            val commentsArray = JSONArray()
            comments.forEach { comment ->
                val commentJson = JSONObject().apply {
                    put("id", comment.id)
                    put("postId", comment.postId)
                    if (comment.identityId != null) put("identityId", comment.identityId) else put("identityId", JSONObject.NULL)
                    put("content", comment.content)
                    put("audioPath", comment.audioPath)
                    put("createdAt", comment.createdAt)
                    put("replyingToCommentId", comment.replyingToCommentId ?: JSONObject.NULL)
                    put("likeCount", comment.likeCount)
                    put("likedBy", comment.likedBy)
                    put("hiddenAt", comment.hiddenAt)
                }
                commentsArray.put(commentJson)
            }
            json.put("comments", commentsArray)
        }
        if (selection.reminders) {
            json.put("postReminderFirings", reminderFiringsJson(postReminderFiringDao.listAll()))
            // v5: timers were missing from full exports, so every restore lost them.
            json.put("postReminders", postRemindersJson(postReminderDao.listAll()))
            json.put("identitySchedules", identitySchedulesJson())
        }
        if (selection.posts) {
            json.put("topicAliases", topicAliasesJson())
            json.put("topicExclusions", topicExclusionsJson())
        }
        // v6 (F-103) / v7 (F-111): portable appearance/UI and app settings configuration.
        if (selection.settings) {
            json.put(
                UiConfigBackupCodec.JSON_KEY,
                UiConfigBackupCodec.encode(UiPreferences.readUiConfig(context))
            )
        }
        if (!selection.isAll) {
            json.put("partial", true)
            json.put("included", JSONArray(selection.includedSections()))
        }

        json.put("exportedAt", System.currentTimeMillis())
        json.put("version", EXPORT_VERSION)

        return json.toString(2)
    }

    /**
     * JSON only: identities (no [IdentityEntity.customAvatarUri]), posts with empty [PostEntity.imageUris],
     * comments, and [post_reminders] rows. For automatic encrypted daily backups (no binary media).
     */
    suspend fun exportTextOnlyForAutoBackup(): String = withContext(Dispatchers.IO) {
        val identities = identityDao.getAllIdentities().first()
        val posts = postDao.getAllPosts().first()
        val comments = commentDao.listAllForBackup()
        val reminders = postReminderDao.listAll()

        val json = JSONObject()
        json.put("kind", "pocket_weibo_text_auto_backup")
        json.put("exportedAt", System.currentTimeMillis())
        json.put("version", AUTO_BACKUP_VERSION)

        val identitiesArray = JSONArray()
        identities.forEach { identity ->
            val identityJson = JSONObject().apply {
                put("id", identity.id)
                put("name", identity.name)
                put("avatarResName", identity.avatarResName)
                put("nationality", identity.nationality)
                put("gender", identity.gender)
                put("birthYear", identity.birthYear)
                put("deathYear", identity.deathYear)
                put("occupation", identity.occupation)
                put("motto", identity.motto)
                put("famousWork", identity.famousWork)
                put("bio", identity.bio)
                put("createdAt", identity.createdAt)
                put("isActive", identity.isActive)
            }
            identitiesArray.put(identityJson)
        }
        json.put("identities", identitiesArray)

        val postsArray = JSONArray()
        posts.forEach { post ->
            val postJson = JSONObject().apply {
                put("id", post.id)
                if (post.identityId != null) put("identityId", post.identityId) else put("identityId", JSONObject.NULL)
                put("content", post.content)
                put("imageUris", "")
                put("extrasJson", post.extrasJson)
                put("createdAt", post.createdAt)
                put("likeCount", post.likeCount)
                put("commentCount", post.commentCount)
                put("isLiked", post.isLiked)
                put("isPinned", post.isPinned)
                if (post.todoDoneAt != null) put("todoDoneAt", post.todoDoneAt) else put("todoDoneAt", JSONObject.NULL)
            }
            postsArray.put(postJson)
        }
        json.put("posts", postsArray)

        val commentsArray = JSONArray()
        comments.forEach { comment ->
            val commentJson = JSONObject().apply {
                put("id", comment.id)
                put("postId", comment.postId)
                if (comment.identityId != null) put("identityId", comment.identityId) else put("identityId", JSONObject.NULL)
                put("content", comment.content)
                put("audioPath", comment.audioPath)
                put("createdAt", comment.createdAt)
                put("replyingToCommentId", comment.replyingToCommentId ?: JSONObject.NULL)
                put("likeCount", comment.likeCount)
                put("likedBy", comment.likedBy)
                put("hiddenAt", comment.hiddenAt)
            }
            commentsArray.put(commentJson)
        }
        json.put("comments", commentsArray)

        val remindersArray = JSONArray()
        reminders.forEach { r ->
            remindersArray.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("postId", r.postId)
                    put("fireAtMillis", r.fireAtMillis)
                    put("repeatRule", r.repeatRule)
                }
            )
        }
        json.put("postReminders", remindersArray)
        json.put("identitySchedules", identitySchedulesJson())
        json.put("postReminderFirings", reminderFiringsJson(postReminderFiringDao.listAll()))
        json.put("topicAliases", topicAliasesJson())
        json.put("topicExclusions", topicExclusionsJson())
        // v5 (F-103): auto backups carry the same portable UI configuration as full exports.
        json.put(
            UiConfigBackupCodec.JSON_KEY,
            UiConfigBackupCodec.encode(UiPreferences.readUiConfig(context))
        )

        json.toString(2)
    }

    /**
     * Writes `data.json` plus files under [PostAttachmentStorage.REL_ROOT],
     * [CommentAttachmentStorage.REL_ROOT], and custom avatars into a ZIP under cache.
     * Re-import via Settings → Import (merge or replace).
     */
    /**
     * FP-P1: ZIP for the share sheet. Uses one fixed file name in [com.pocketweibo.data.media.ShareCache]
     * so repeated exports overwrite instead of piling up full copies of all media in cache.
     */
    suspend fun exportAllDataZip(
        selection: BackupExportSelection = BackupExportSelection.All
    ): File = withContext(Dispatchers.IO) {
        val dir = com.pocketweibo.data.media.ShareCache.dir(context)
        // Remove timestamped copies written by older versions.
        dir.listFiles()?.filter { it.name.startsWith("pocket_weibo_backup_") && it.name.endsWith(".zip") }
            ?.forEach { it.delete() }
        val outFile = com.pocketweibo.data.media.ShareCache.file(context, "pocket_weibo_backup.zip")
        FileOutputStream(outFile).use { writeAllDataZip(it, selection) }
        outFile
    }

    /** FP-P1: streams the ZIP straight to a user-chosen document (SAF); no cache copy. */
    suspend fun exportAllDataZipTo(
        uri: Uri,
        selection: BackupExportSelection = BackupExportSelection.All
    ): Boolean = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri, "w") ?: return@withContext false
        out.use { writeAllDataZip(it, selection) }
        true
    }

    suspend fun writeAllDataZip(
        target: java.io.OutputStream,
        selection: BackupExportSelection = BackupExportSelection.All
    ) {
        val json = exportAllData(selection)
        ZipOutputStream(target.buffered()).use { zos ->
            val jsonBytes = json.toByteArray(Charsets.UTF_8)
            zos.putNextEntry(ZipEntry("data.json"))
            zos.write(jsonBytes)
            zos.closeEntry()
            val posts = if (selection.posts) postDao.getAllPosts().first() else emptyList()
            for (post in posts) {
                val paths = PostAttachmentStorage.parseStoredPaths(post.imageUris)
                for (rel in paths) {
                    val f = PostAttachmentStorage.fileForRelativePath(context, rel)
                    if (f.isFile) {
                        zos.putNextEntry(ZipEntry(rel.replace(File.separatorChar, '/')))
                        f.inputStream().use { input -> input.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
                val audio = post.audioPath.trim()
                if (audio.isNotEmpty()) {
                    val af = PostAttachmentStorage.fileForRelativePath(context, audio)
                    if (af.isFile) {
                        zos.putNextEntry(ZipEntry(audio.replace(File.separatorChar, '/')))
                        af.inputStream().use { input -> input.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            val identitiesZip = if (selection.identities) {
                identityDao.getAllIdentities().first()
            } else {
                emptyList()
            }
            for (ident in identitiesZip) {
                val rel = ident.customAvatarUri?.trim()?.takeIf { it.isNotEmpty() && !it.contains("://") }
                    ?: continue
                val f = IdentityAvatarStorage.fileForRelativePath(context, rel)
                if (f.isFile) {
                    zos.putNextEntry(ZipEntry(rel.replace(File.separatorChar, '/')))
                    f.inputStream().use { input -> input.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            val commentsZip = if (selection.comments) commentDao.listAllForBackup() else emptyList()
            for (c in commentsZip) {
                val rel = c.audioPath.trim()
                if (rel.isEmpty()) continue
                val cf = CommentAttachmentStorage.fileForRelativePath(context, rel)
                if (cf.isFile) {
                    zos.putNextEntry(ZipEntry(rel.replace(File.separatorChar, '/')))
                    cf.inputStream().use { input -> input.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
    }

    suspend fun exportAllDataToMarkdown(
        selection: BackupExportSelection = BackupExportSelection.All
    ): String = exportAllDataMarkdown(
        context = context,
        identityDao = identityDao,
        postDao = postDao,
        commentDao = commentDao,
        postReminderDao = postReminderDao,
        identityScheduleDao = identityScheduleDao,
        selection = selection,
    )

    fun postRemindersJson(rows: List<PostReminderEntity>): JSONArray = JSONArray().apply {
        rows.forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("postId", r.postId)
                put("fireAtMillis", r.fireAtMillis)
                put("repeatRule", r.repeatRule)
            })
        }
    }

    suspend fun identitySchedulesJson(): JSONArray = JSONArray().apply {
        identityScheduleDao.listAll().forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("identityId", r.identityId)
                put("hour", r.hour)
                put("minute", r.minute)
                put("daysOfWeek", r.daysOfWeek)
                put("enabled", r.enabled)
            })
        }
    }

    /**
     * One-shot reminders whose time has passed while they were only in a backup are dropped;
     * repeating ones are rolled forward to the next occurrence after [now]. Returns null to skip.
     */
}
