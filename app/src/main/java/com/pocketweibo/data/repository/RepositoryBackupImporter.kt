package com.pocketweibo.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.pocketweibo.data.backup.ZipSafety
import com.pocketweibo.data.local.AppDatabase
import com.pocketweibo.data.local.dao.IdentityScheduleDao
import com.pocketweibo.data.local.dao.CommentDao
import com.pocketweibo.data.local.dao.IdentityDao
import com.pocketweibo.data.local.dao.PostDao
import com.pocketweibo.data.local.dao.PostReminderDao
import com.pocketweibo.data.local.dao.PostReminderFiringDao
import com.pocketweibo.data.local.dao.TopicDao
import com.pocketweibo.data.local.entity.TopicAliasEntity
import com.pocketweibo.data.local.entity.TopicExclusionEntity
import com.pocketweibo.data.media.CommentAttachmentStorage
import com.pocketweibo.data.media.IdentityAvatarStorage
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.data.prefs.UiConfigBackupCodec
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.diagnostic.DiagnosticLog
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class RepositoryBackupImporter(
    private val database: AppDatabase,
    private val identityDao: IdentityDao,
    private val identityScheduleDao: IdentityScheduleDao,
    private val postDao: PostDao,
    private val commentDao: CommentDao,
    private val postReminderDao: PostReminderDao,
    private val postReminderFiringDao: PostReminderFiringDao,
    private val topicDao: TopicDao,
    private val context: Context,
    private val codec: BackupImportCodec,
    private val onRescheduleReminders: suspend () -> Unit,
    private val onRescheduleSchedules: suspend () -> Unit,
) {
    suspend fun importData(jsonString: String): Boolean =
        importData(jsonString, override = false, mergeAttachmentStaging = null, skipClearOnOverride = false)

    suspend fun importData(jsonString: String, override: Boolean): Boolean =
        importData(jsonString, override, mergeAttachmentStaging = null, skipClearOnOverride = false)

    /**
     * Detects ZIP (PK…) vs UTF-8 JSON text. ZIP must contain [data.json] and optional [PostAttachmentStorage.REL_ROOT]/.
     */
    suspend fun importBackupFromUri(uri: Uri, override: Boolean): Boolean {
        val isZip = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { raw ->
                val buffered = BufferedInputStream(raw)
                buffered.mark(8)
                val sig = ByteArray(4)
                if (buffered.read(sig) != 4) return@use false
                sig[0] == 0x50.toByte() && sig[1] == 0x4b.toByte()
            } ?: false
        }
        return try {
            if (isZip) {
                importZipBackup(uri, override)
            } else {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    }.orEmpty()
                }
                importData(text, override, mergeAttachmentStaging = null, skipClearOnOverride = false)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * REVIEW-3 §1.1/§1.2/§6.1: both modes extract into a private staging dir first (Zip Slip guard,
     * streamed with size caps), validate `data.json`, then import. Replace mode only swaps the live
     * media trees after the database transaction has committed, so a failed import leaves the
     * existing data and media untouched.
     */
    private suspend fun importZipBackup(uri: Uri, override: Boolean): Boolean = withContext(Dispatchers.IO) {
        val staging = File(context.filesDir, "pw_import_staging_${System.currentTimeMillis()}")
        try {
            val rejected = context.contentResolver.openInputStream(uri)?.use { raw ->
                ZipSafety.extractTo(raw, staging)
            } ?: return@withContext false
            if (rejected.isNotEmpty()) {
                DiagnosticLog.w("PW_Import", "skipped ${rejected.size} unsafe ZIP entries")
            }
            val jsonFile = File(staging, "data.json")
            if (!jsonFile.isFile) return@withContext false
            val jsonText = jsonFile.readText()
            JSONObject(jsonText.trim().trimStart('\uFEFF')) // validate before touching anything
            if (override) {
                importData(jsonText, override = true, mergeAttachmentStaging = null, replaceMediaFrom = staging)
            } else {
                importData(jsonText, override = false, mergeAttachmentStaging = staging)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            staging.deleteRecursively()
        }
    }

    private val mediaRoots = listOf(
        PostAttachmentStorage.REL_ROOT,
        CommentAttachmentStorage.REL_ROOT,
        IdentityAvatarStorage.REL_ROOT
    )

    /** Replaces live media trees with the ones in [staging]; rolls back on failure. */
    private fun swapMediaTrees(staging: File?) {
        val moved = mutableListOf<String>()
        try {
            for (root in mediaRoots) {
                val live = File(context.filesDir, root)
                val old = File(context.filesDir, "$root.old")
                old.deleteRecursively()
                if (live.exists() && !live.renameTo(old)) throw java.io.IOException("cannot move $root")
                moved += root
                val src = staging?.let { File(it, root) }
                if (src != null && src.exists() && !src.renameTo(live)) {
                    src.copyRecursively(live, overwrite = true)
                }
            }
            for (root in mediaRoots) File(context.filesDir, "$root.old").deleteRecursively()
        } catch (e: Exception) {
            for (root in moved) {
                val live = File(context.filesDir, root)
                val old = File(context.filesDir, "$root.old")
                if (old.exists()) {
                    live.deleteRecursively()
                    old.renameTo(live)
                }
            }
            throw e
        }
    }

    suspend fun importData(
        jsonString: String,
        override: Boolean,
        mergeAttachmentStaging: File?,
        skipClearOnOverride: Boolean = false,
        /** Replace mode only: staging dir whose media trees replace the live ones after commit. */
        replaceMediaFrom: File? = null
    ): Boolean {
        var sideEffects: BackupImportCodec.ClearSideEffects? = null
        var uiConfigJson: JSONObject? = null
        var partialBackup = false
        return try {
            // Roadmap P0 / REVIEW-3 §1.2: all DB writes are atomic; file and alarm side effects
            // of the clear run only after the transaction has committed.
            database.withTransaction {
            val json = JSONObject(jsonString.trim().trimStart('\uFEFF'))
            uiConfigJson = json.optJSONObject(UiConfigBackupCodec.JSON_KEY)
            // F-111: partial exports must never wipe sections they did not include.
            partialBackup = json.optBoolean("partial", false)
            val replace = override && !partialBackup

            if (replace) {
                if (!skipClearOnOverride) sideEffects = codec.clearAllRows()
                if (json.has("identities")) {
                    val identitiesArray = json.getJSONArray("identities")
                    for (i in 0 until identitiesArray.length()) {
                        val identityJson = identitiesArray.getJSONObject(i)
                        identityDao.insert(codec.identityFromJson(identityJson, identityJson.getLong("id")))
                    }
                }
                if (json.has("posts")) {
                    val postsArray = json.getJSONArray("posts")
                    for (i in 0 until postsArray.length()) {
                        val postJson = postsArray.getJSONObject(i)
                        postDao.insert(codec.postFromJson(postJson, postJson.getLong("id")))
                    }
                }
                if (json.has("comments")) {
                    val commentsArray = json.getJSONArray("comments")
                    for (i in 0 until commentsArray.length()) {
                        val commentJson = commentsArray.getJSONObject(i)
                        commentDao.insert(codec.commentFromJson(commentJson, commentJson.getLong("id")))
                    }
                }
                if (json.has("postReminderFirings")) {
                    val firingsArray = json.getJSONArray("postReminderFirings")
                    for (i in 0 until firingsArray.length()) {
                        val firingJson = firingsArray.getJSONObject(i)
                        postReminderFiringDao.insert(
                            codec.firingFromJson(
                                firingJson,
                                id = firingJson.optLong("id", 0L),
                                postId = firingJson.getLong("postId")
                            )
                        )
                    }
                }
                // Timers: ids are preserved in replace mode, so backup ids map to themselves.
                val importedPostIds = postDao.listAllIds().toHashSet()
                val importedIdentityIds = identityDao.listAllIds().toHashSet()
                json.optJSONArray("postReminders")?.let { arr ->
                    codec.insertRemindersFromJson(arr) { id -> id.takeIf { it in importedPostIds } }
                }
                json.optJSONArray("identitySchedules")?.let { arr ->
                    codec.insertSchedulesFromJson(arr) { id -> id.takeIf { it in importedIdentityIds } }
                }
                if (json.has("topicAliases")) {
                    val aliasesArray = json.getJSONArray("topicAliases")
                    for (i in 0 until aliasesArray.length()) {
                        val aliasJson = aliasesArray.getJSONObject(i)
                        topicDao.upsertAlias(
                            TopicAliasEntity(
                                fromKey = aliasJson.getString("fromKey"),
                                toKey = aliasJson.getString("toKey")
                            )
                        )
                    }
                }
                if (json.has("topicExclusions")) {
                    val exclusionsArray = json.getJSONArray("topicExclusions")
                    for (i in 0 until exclusionsArray.length()) {
                        val exclusionJson = exclusionsArray.getJSONObject(i)
                        topicDao.insertExclusion(
                            TopicExclusionEntity(
                                topicKey = exclusionJson.getString("topicKey"),
                                postId = exclusionJson.getLong("postId")
                            )
                        )
                    }
                }
            } else {
                val identityOldToNew = mutableMapOf<Long, Long>()
                if (json.has("identities")) {
                    val identitiesArray = json.getJSONArray("identities")
                    for (i in 0 until identitiesArray.length()) {
                        val identityJson = identitiesArray.getJSONObject(i)
                        val oldId = identityJson.getLong("id")
                        val parsed = codec.identityFromJson(identityJson, 0L)
                        val toInsert = if (mergeAttachmentStaging != null) {
                            parsed.copy(customAvatarUri = null)
                        } else {
                            parsed
                        }
                        val newId = identityDao.insert(toInsert)
                        identityOldToNew[oldId] = newId
                        if (mergeAttachmentStaging != null) {
                            val oldPath = identityJson.optString("customAvatarUri", "").takeIf { it.isNotBlank() }
                            if (!oldPath.isNullOrBlank() &&
                                codec.mergeStagingIdentityAvatar(mergeAttachmentStaging, oldPath, newId)
                            ) {
                                val cur = identityDao.getIdentityById(newId)!!
                                identityDao.update(
                                    cur.copy(customAvatarUri = IdentityAvatarStorage.relativePath(newId))
                                )
                            }
                        }
                    }
                }
                val postOldToNew = mutableMapOf<Long, Long>()
                if (json.has("posts")) {
                    val postsArray = json.getJSONArray("posts")
                    for (i in 0 until postsArray.length()) {
                        val postJson = postsArray.getJSONObject(i)
                        val oldPostId = postJson.getLong("id")
                        val newIdentityId: Long? = if (postJson.isNull("identityId")) {
                            null
                        } else {
                            identityOldToNew[postJson.getLong("identityId")]
                        }
                        val stripImages = mergeAttachmentStaging != null
                        val newPostId = postDao.insert(
                            codec.postFromJson(
                                postJson,
                                id = 0L,
                                imageUrisOverride = if (stripImages) "" else null,
                                audioPathOverride = if (stripImages) "" else null,
                                identityId = newIdentityId,
                                useIdentityFromJson = false
                            )
                        )
                        postOldToNew[oldPostId] = newPostId
                        if (mergeAttachmentStaging != null) {
                            val mergedImages = codec.mergeStagingAttachments(
                                mergeAttachmentStaging,
                                oldPostId,
                                newPostId,
                                postJson.optString("imageUris", "")
                            )
                            val mergedAudio = codec.mergeStagingAudio(
                                mergeAttachmentStaging,
                                oldPostId,
                                newPostId,
                                postJson.optString("audioPath", "")
                            )
                            if (mergedImages.isNotEmpty() || mergedAudio.isNotEmpty()) {
                                val current = postDao.getPostEntityById(newPostId)!!
                                postDao.update(
                                    current.copy(
                                        imageUris = mergedImages.ifEmpty { current.imageUris },
                                        audioPath = mergedAudio.ifEmpty { current.audioPath },
                                    )
                                )
                            }
                        }
                    }
                }
                if (json.has("comments")) {
                    val commentsArray = json.getJSONArray("comments")
                    val sorted = (0 until commentsArray.length())
                        .map { commentsArray.getJSONObject(it) }
                        .sortedBy { it.getLong("createdAt") }
                    val commentOldToNew = mutableMapOf<Long, Long>()
                    for (commentJson in sorted) {
                        val oldPostId = commentJson.getLong("postId")
                        val newPostId = postOldToNew[oldPostId] ?: continue
                        val newIdentityId: Long? = if (commentJson.isNull("identityId")) {
                            null
                        } else {
                            identityOldToNew[commentJson.getLong("identityId")]
                        }
                        val oldCommentId = commentJson.getLong("id")
                        val oldReplying = when {
                            !commentJson.has("replyingToCommentId") ||
                                commentJson.isNull("replyingToCommentId") -> null
                            else -> commentJson.getLong("replyingToCommentId")
                        }
                        val newReplying = oldReplying?.let { commentOldToNew[it] }
                        val stripAudio = mergeAttachmentStaging != null
                        val newCommentId = commentDao.insert(
                            codec.commentFromJson(
                                commentJson,
                                id = 0L,
                                postId = newPostId,
                                identityId = newIdentityId,
                                useFixedPostAndIdentity = true,
                                replyingToCommentId = newReplying,
                                useExplicitReplying = true,
                                audioPathOverride = if (stripAudio) "" else null,
                            )
                        )
                        commentOldToNew[oldCommentId] = newCommentId
                        if (mergeAttachmentStaging != null) {
                            val mergedAudio = codec.mergeStagingCommentAudio(
                                mergeAttachmentStaging,
                                oldCommentId,
                                newCommentId,
                                commentJson.optString("audioPath", ""),
                            )
                            if (mergedAudio.isNotEmpty()) {
                                val cur = commentDao.getEntityById(newCommentId)!!
                                commentDao.update(cur.copy(audioPath = mergedAudio))
                            }
                        }
                    }
                }
                if (json.has("postReminderFirings")) {
                    val firingsArray = json.getJSONArray("postReminderFirings")
                    for (i in 0 until firingsArray.length()) {
                        val firingJson = firingsArray.getJSONObject(i)
                        val newPostId = postOldToNew[firingJson.getLong("postId")] ?: continue
                        postReminderFiringDao.insert(
                            codec.firingFromJson(firingJson, id = 0L, postId = newPostId)
                        )
                    }
                }
                json.optJSONArray("postReminders")?.let { arr ->
                    codec.insertRemindersFromJson(arr) { id -> postOldToNew[id] }
                }
                json.optJSONArray("identitySchedules")?.let { arr ->
                    codec.insertSchedulesFromJson(arr) { id -> identityOldToNew[id] }
                }
                if (json.has("topicAliases")) {
                    val aliasesArray = json.getJSONArray("topicAliases")
                    for (i in 0 until aliasesArray.length()) {
                        val aliasJson = aliasesArray.getJSONObject(i)
                        topicDao.upsertAlias(
                            TopicAliasEntity(
                                fromKey = aliasJson.getString("fromKey").lowercase(Locale.ROOT),
                                toKey = aliasJson.getString("toKey").lowercase(Locale.ROOT)
                            )
                        )
                    }
                }
                if (json.has("topicExclusions")) {
                    val exclusionsArray = json.getJSONArray("topicExclusions")
                    for (i in 0 until exclusionsArray.length()) {
                        val exclusionJson = exclusionsArray.getJSONObject(i)
                        val newPostId = postOldToNew[exclusionJson.getLong("postId")] ?: continue
                        topicDao.insertExclusion(
                            TopicExclusionEntity(
                                topicKey = exclusionJson.getString("topicKey").lowercase(Locale.ROOT),
                                postId = newPostId
                            )
                        )
                    }
                }
            }

            }
            if (override && !partialBackup) {
                sideEffects?.let { codec.applyClearSideEffects(it) }
                swapMediaTrees(replaceMediaFrom)
            }
            // Re-arm alarms for restored timers in both modes (schedule() replaces existing ones).
            onRescheduleReminders()
            onRescheduleSchedules()
            // F-103: appearance/UI customization is applied only after the DB transaction commits;
            // old backups without `uiPreferences` leave current preferences untouched.
            if (uiConfigJson != null) {
                runCatching { UiPreferences.applyUiConfigBackup(context, uiConfigJson) }
                    .onFailure {
                        DiagnosticLog.w("PW_Backup", "apply uiPreferences failed: ${it.message}")
                    }
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * REVIEW-3 §2.4: removes media folders whose post / comment / identity row no longer exists
     * (left behind by crashes or failed imports). Only numeric-id entries are touched.
     */
    suspend fun sweepOrphanMedia(): Int = withContext(Dispatchers.IO) {
        val postIds = postDao.listAllIds().toHashSet()
        val commentIds = commentDao.listAllIds().toHashSet()
        val identityIds = identityDao.listAllIds().toHashSet()
        var removed = 0
        PostAttachmentStorage.rootDir(context).listFiles()?.forEach { f ->
            val id = f.name.toLongOrNull() ?: return@forEach
            if (id !in postIds && f.deleteRecursively()) removed++
        }
        CommentAttachmentStorage.rootDir(context).listFiles()?.forEach { f ->
            val id = f.name.toLongOrNull() ?: return@forEach
            if (id !in commentIds && f.deleteRecursively()) removed++
        }
        java.io.File(context.filesDir, IdentityAvatarStorage.REL_ROOT).listFiles()?.forEach { f ->
            val id = f.nameWithoutExtension.toLongOrNull() ?: return@forEach
            if (id !in identityIds && f.delete()) removed++
        }
        removed
    }

    suspend fun clearAllData() {
        val effects = database.withTransaction { codec.clearAllRows() }
        codec.applyClearSideEffects(effects)
        PostAttachmentStorage.deleteEntireAttachmentTree(context)
        CommentAttachmentStorage.deleteEntireTree(context)
        IdentityAvatarStorage.deleteEntireTree(context)
    }
}
