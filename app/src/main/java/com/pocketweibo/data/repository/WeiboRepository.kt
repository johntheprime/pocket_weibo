package com.pocketweibo.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.pocketweibo.data.local.AppDatabase
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.backup.ZipSafety
import kotlinx.coroutines.flow.flatMapLatest
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pocketweibo.data.local.dao.CommentDao
import com.pocketweibo.data.local.dao.CommentSearchRow
import com.pocketweibo.data.local.dao.CommentWithIdentity
import com.pocketweibo.data.local.dao.IdentityDao
import com.pocketweibo.data.local.dao.IdentityScheduleDao
import com.pocketweibo.data.local.dao.IdentityScheduleWithIdentityName
import com.pocketweibo.data.backup.BackupExportSelection
import com.pocketweibo.data.backup.IdentityBatchImportOutcome
import com.pocketweibo.data.local.dao.PostDao
import com.pocketweibo.data.local.dao.LastReminderFiring
import com.pocketweibo.data.local.dao.PostReminderDao
import com.pocketweibo.data.local.dao.PostReminderFiringDao
import com.pocketweibo.data.local.dao.PostReminderWithPreview
import com.pocketweibo.data.local.dao.PostWithIdentity
import com.pocketweibo.data.local.dao.TopicDao
import com.pocketweibo.data.local.entity.CommentEntity
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.local.entity.IdentityScheduleEntity
import com.pocketweibo.data.local.entity.PostEntity
import com.pocketweibo.data.local.entity.PostReminderEntity
import com.pocketweibo.data.local.entity.TopicAliasEntity
import com.pocketweibo.data.local.entity.TopicExclusionEntity
import com.pocketweibo.data.media.CommentAttachmentStorage
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.data.media.PostVoice
import com.pocketweibo.reminder.ReminderRepeatRule
import com.pocketweibo.ui.util.resolveTopicKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale

private val Context.draftDataStore by preferencesDataStore(name = "draft")

class WeiboRepository(
    private val database: AppDatabase,
    private val identityDao: IdentityDao,
    private val identityScheduleDao: IdentityScheduleDao,
    private val postDao: PostDao,
    private val commentDao: CommentDao,
    private val postReminderDao: PostReminderDao,
    private val postReminderFiringDao: PostReminderFiringDao,
    private val topicDao: TopicDao,
    private val context: Context
) {

    private val identityDelegate = RepositoryIdentityDelegate(
        database = database,
        identityDao = identityDao,
        identityScheduleDao = identityScheduleDao,
        context = context,
    )
    private val backupExporter = RepositoryBackupExporter(
        identityDao = identityDao,
        identityScheduleDao = identityScheduleDao,
        postDao = postDao,
        commentDao = commentDao,
        postReminderDao = postReminderDao,
        postReminderFiringDao = postReminderFiringDao,
        topicDao = topicDao,
        context = context,
    )
    private val backupCodec = BackupImportCodec(
        context = context,
        identityDao = identityDao,
        identityScheduleDao = identityScheduleDao,
        postDao = postDao,
        commentDao = commentDao,
        postReminderDao = postReminderDao,
        postReminderFiringDao = postReminderFiringDao,
        topicDao = topicDao,
    )
    private val backupImporter = RepositoryBackupImporter(
        database = database,
        identityDao = identityDao,
        identityScheduleDao = identityScheduleDao,
        postDao = postDao,
        commentDao = commentDao,
        postReminderDao = postReminderDao,
        postReminderFiringDao = postReminderFiringDao,
        topicDao = topicDao,
        context = context,
        codec = backupCodec,
        onRescheduleReminders = { rescheduleAllPostRemindersFromDb() },
        onRescheduleSchedules = { identityDelegate.rescheduleAllIdentitySchedulesFromDb() },
    )

    private val reminderDelegate = RepositoryReminderDelegate(
        identityDao = identityDao,
        postDao = postDao,
        postReminderDao = postReminderDao,
        postReminderFiringDao = postReminderFiringDao,
        context = context,
    )

    // Reminder delegates.
    suspend fun schedulePostReminder(
        postId: Long,
        fireAtMillis: Long,
        repeatRule: String = ReminderRepeatRule.NONE
    ) = reminderDelegate.schedulePostReminder(postId, fireAtMillis, repeatRule)
    suspend fun backfillRemindersToCalendar(): CalendarBackfillResult = reminderDelegate.backfillRemindersToCalendar()
    suspend fun removeAllCalendarEvents() = reminderDelegate.removeAllCalendarEvents()
    suspend fun rescheduleAllPostRemindersFromDb() = reminderDelegate.rescheduleAllPostRemindersFromDb()
    fun observePendingRemindersWithPreview(): Flow<List<PostReminderWithPreview>> = reminderDelegate.observePendingRemindersWithPreview()
    fun observePostReminders(): Flow<List<PostReminderEntity>> = reminderDelegate.observePostReminders()
    fun observeLastReminderFirings(): Flow<List<LastReminderFiring>> = reminderDelegate.observeLastReminderFirings()
    suspend fun cancelReminderById(reminderId: Long) = reminderDelegate.cancelReminderById(reminderId)

    // Identity & schedule delegates.
    suspend fun getIdentityById(id: Long): IdentityEntity? = identityDelegate.getIdentityById(id)
    suspend fun insertIdentity(identity: IdentityEntity): Long = identityDelegate.insertIdentity(identity)
    suspend fun ensureAnonymousIdentity(): Long = identityDelegate.ensureAnonymousIdentity()
    /** Author for posts/comments: active user identity, or the default anonymous account. */
    suspend fun activeOrAnonymousIdentity(): IdentityEntity? =
        activeIdentity.first() ?: getIdentityById(ensureAnonymousIdentity())
    suspend fun ensureHealthyActiveIdentity() = identityDelegate.ensureHealthyActiveIdentity()
    suspend fun updateIdentity(identity: IdentityEntity) = identityDelegate.updateIdentity(identity)
    suspend fun clearCustomAvatar(identityId: Long) = identityDelegate.clearCustomAvatar(identityId)
    suspend fun saveIdentityWithAvatarOptions(
        identity: IdentityEntity,
        pickedAvatarUri: Uri?,
        deleteCustomAvatar: Boolean
    ): Long = identityDelegate.saveIdentityWithAvatarOptions(identity, pickedAvatarUri, deleteCustomAvatar)
    suspend fun deleteIdentity(identity: IdentityEntity) = identityDelegate.deleteIdentity(identity)
    suspend fun exportIdentitiesJson(): String = identityDelegate.exportIdentitiesJson()
    suspend fun importIdentitiesFromJson(raw: String): IdentityBatchImportOutcome =
        identityDelegate.importIdentitiesFromJson(raw)
    suspend fun setActiveIdentity(id: Long) = identityDelegate.setActiveIdentity(id)
    fun observeIdentitySchedules(): Flow<List<IdentityScheduleWithIdentityName>> = identityDelegate.observeIdentitySchedules()
    suspend fun insertIdentitySchedule(schedule: IdentityScheduleEntity): Long = identityDelegate.insertIdentitySchedule(schedule)
    suspend fun updateIdentitySchedule(schedule: IdentityScheduleEntity) = identityDelegate.updateIdentitySchedule(schedule)
    suspend fun deleteIdentitySchedule(scheduleId: Long) = identityDelegate.deleteIdentitySchedule(scheduleId)
    suspend fun setIdentityScheduleEnabled(scheduleId: Long, enabled: Boolean) = identityDelegate.setIdentityScheduleEnabled(scheduleId, enabled)
    suspend fun rescheduleAllIdentitySchedulesFromDb() = identityDelegate.rescheduleAllIdentitySchedulesFromDb()

    // Backup / export delegates.
    suspend fun exportAllData(
        selection: BackupExportSelection = BackupExportSelection.All
    ): String = backupExporter.exportAllData(selection)
    suspend fun exportTextOnlyForAutoBackup(): String = backupExporter.exportTextOnlyForAutoBackup()
    suspend fun exportAllDataZip(
        selection: BackupExportSelection = BackupExportSelection.All
    ): File = backupExporter.exportAllDataZip(selection)
    suspend fun exportAllDataZipTo(
        uri: Uri,
        selection: BackupExportSelection = BackupExportSelection.All
    ): Boolean = backupExporter.exportAllDataZipTo(uri, selection)
    suspend fun exportAllDataToMarkdown(
        selection: BackupExportSelection = BackupExportSelection.All
    ): String = backupExporter.exportAllDataToMarkdown(selection)
    suspend fun importData(jsonString: String): Boolean = backupImporter.importData(jsonString)
    suspend fun importData(jsonString: String, override: Boolean): Boolean = backupImporter.importData(jsonString, override)
    suspend fun importBackupFromUri(uri: Uri, override: Boolean): Boolean = backupImporter.importBackupFromUri(uri, override)
    suspend fun importData(
        jsonString: String,
        override: Boolean,
        mergeAttachmentStaging: File?,
        skipClearOnOverride: Boolean = false,
        replaceMediaFrom: File? = null
    ): Boolean = backupImporter.importData(
        jsonString = jsonString,
        override = override,
        mergeAttachmentStaging = mergeAttachmentStaging,
        skipClearOnOverride = skipClearOnOverride,
        replaceMediaFrom = replaceMediaFrom
    )
    suspend fun sweepOrphanMedia(): Int = backupImporter.sweepOrphanMedia()
    suspend fun clearAllData() = backupImporter.clearAllData()

    val allIdentities: Flow<List<IdentityEntity>> = identityDao.getAllIdentities()
    val activeIdentity: Flow<IdentityEntity?> =
        identityDao.getActiveIdentity(AnonymousIdentity.NAME_KEY)
    val allPosts: Flow<List<PostWithIdentity>> = postDao.getAllPosts()
    val allCommentsForSearch: Flow<List<CommentSearchRow>> = commentDao.observeAllCommentsForSearch()
    val topicAliases: Flow<List<TopicAliasEntity>> = topicDao.observeAliases()
    val topicExclusions: Flow<List<TopicExclusionEntity>> = topicDao.observeExclusions()

    suspend fun insertPost(post: PostEntity): Long = postDao.insert(post)

    /**
     * Creates a post and copies [galleryUris] into app-private storage under [PostAttachmentStorage.REL_ROOT].
     * [content] may be blank when only images are attached.
     * Prefer [insertPostWithPreparedGallery] from compose when images are already prepared (faster send).
     */
    suspend fun insertPostWithGallery(
        identityId: Long,
        content: String,
        galleryUris: List<Uri>,
        storeOriginalQuality: Boolean = false
    ): Long {
        if (galleryUris.isEmpty()) {
            return insertPostWithPreparedGallery(identityId, content, emptyList())
        }
        val prepared = withContext(Dispatchers.IO) {
            galleryUris.take(9).mapNotNull { uri ->
                PostAttachmentStorage.prepareOneGalleryImage(context, uri, storeOriginalQuality)
            }
        }
        return insertPostWithPreparedGallery(identityId, content, prepared)
    }

    /**
     * Inserts a post and moves [preparedFiles] (from [PostAttachmentStorage.prepareOneGalleryImage]) into
     * [PostAttachmentStorage.REL_ROOT] for that post. Deletes each prepared file after a successful move.
     */
    suspend fun insertPostWithPreparedGallery(
        identityId: Long,
        content: String,
        preparedFiles: List<File>,
        preparedVoice: File? = null,
    ): Long {
        val base = PostEntity(
            identityId = identityId,
            content = content.trim(),
            imageUris = "",
            audioPath = "",
            extrasJson = "{}"
        )
        val newId = postDao.insert(base)
        var imageJson = ""
        if (preparedFiles.isNotEmpty()) {
            imageJson = PostAttachmentStorage.movePreparedFilesIntoPost(context, newId, preparedFiles)
        }
        var audioRel = ""
        if (preparedVoice != null) {
            audioRel = PostAttachmentStorage.movePreparedVoiceIntoPost(context, newId, preparedVoice)
        }
        if (imageJson.isNotEmpty() || audioRel.isNotEmpty()) {
            val cur = postDao.getPostEntityById(newId)!!
            postDao.update(
                cur.copy(
                    imageUris = imageJson.ifEmpty { cur.imageUris },
                    audioPath = audioRel.ifEmpty { cur.audioPath },
                )
            )
        }
        return newId
    }

    suspend fun getPostEntityById(id: Long): PostEntity? = postDao.getPostEntityById(id)

    suspend fun deletePost(post: PostEntity) {
        reminderDelegate.cancelPostRemindersInternal(post.id)
        for (cid in commentDao.listCommentIdsForPost(post.id)) {
            CommentAttachmentStorage.deleteForComment(context, cid)
        }
        PostAttachmentStorage.deleteAllForPost(context, post.id)
        postDao.delete(post)
    }

    suspend fun setTodoDoneAt(postId: Long, doneAt: Long?) {
        postDao.setTodoDoneAt(postId, doneAt)
    }

    /**
     * Manually merges [fromKey] into [toKey]. Existing chains that pointed at [fromKey]
     * are retargeted, and post exclusions move with the topic.
     */
    suspend fun mergeTopics(fromKey: String, toKey: String) = withContext(Dispatchers.IO) {
        val from = fromKey.lowercase(Locale.ROOT)
        val to = toKey.lowercase(Locale.ROOT)
        if (from.isBlank() || to.isBlank() || from == to) return@withContext
        val existing = topicDao.listAliases().associate { it.fromKey to it.toKey }
        // Refuse cycles such as a → b while b already resolves to a.
        if (resolveTopicKey(to, existing) == from) return@withContext
        database.withTransaction {
            topicDao.retargetAliases(fromKey = from, toKey = to)
            topicDao.copyExclusions(fromKey = from, toKey = to)
            topicDao.clearExclusions(topicKey = from)
            topicDao.upsertAlias(TopicAliasEntity(fromKey = from, toKey = to))
        }
    }

    /** Drops merge aliases that currently resolve to [canonicalKey], splitting them back out. */
    suspend fun unmergeTopicAliases(canonicalKey: String) = withContext(Dispatchers.IO) {
        val resolvedTarget = canonicalKey.lowercase(Locale.ROOT)
        val aliases = topicDao.listAliases()
        val fromKeys = aliases
            .filter { resolveTopicKey(it.fromKey, assocAliases(aliases)) == resolvedTarget }
            .map { it.fromKey }
        if (fromKeys.isNotEmpty()) topicDao.deleteAliases(fromKeys)
    }

    suspend fun excludePostFromTopic(topicKey: String, postId: Long) = withContext(Dispatchers.IO) {
        topicDao.insertExclusion(
            TopicExclusionEntity(
                topicKey = topicKey.lowercase(Locale.ROOT),
                postId = postId
            )
        )
    }

    suspend fun restoreExcludedPosts(topicKey: String) = withContext(Dispatchers.IO) {
        topicDao.clearExclusions(topicKey.lowercase(Locale.ROOT))
    }

    private fun assocAliases(rows: List<TopicAliasEntity>): Map<String, String> =
        rows.associate { it.fromKey to it.toKey }

    suspend fun togglePostLike(postId: Long) = postDao.toggleLike(postId)
    suspend fun togglePostPin(postId: Long) = postDao.togglePin(postId)

    /** BUG-002: like-state is computed for the currently active identity (exact id match). */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun getCommentsByPost(postId: Long): Flow<List<CommentWithIdentity>> =
        activeIdentity.flatMapLatest { identity ->
            commentDao.getCommentsByPost(postId, identity?.id ?: -1L)
        }

    suspend fun insertComment(comment: CommentEntity): Long = database.withTransaction {
        val newId = commentDao.insert(comment)
        postDao.incrementCommentCount(comment.postId)
        newId
    }

    /**
     * Adds a comment; [text] may be blank when [preparedVoice] is set (stored as [PostVoice.STORED_PLACEHOLDER]).
     * Returns new row id, or **-1** when nothing to insert or voice file could not be saved.
     */
    suspend fun insertCommentWithOptionalVoice(
        postId: Long,
        identityId: Long,
        text: String,
        preparedVoice: File?,
        replyingToCommentId: Long? = null,
    ): Long {
        val trimmed = text.trim()
        val hasVoice = preparedVoice != null && preparedVoice.isFile && preparedVoice.length() > 0L
        if (trimmed.isEmpty() && !hasVoice) return -1L
        val content = if (hasVoice && trimmed.isEmpty()) PostVoice.STORED_PLACEHOLDER else trimmed
        val newId = commentDao.insert(
            CommentEntity(
                postId = postId,
                identityId = identityId,
                content = content,
                replyingToCommentId = replyingToCommentId,
            )
        )
        postDao.incrementCommentCount(postId)
        if (hasVoice) {
            val rel = CommentAttachmentStorage.movePreparedVoiceIntoComment(context, newId, preparedVoice!!)
            if (rel.isEmpty()) {
                val inserted = commentDao.getEntityById(newId)!!
                commentDao.delete(inserted)
                postDao.decrementCommentCount(postId)
                return -1L
            }
            val cur = commentDao.getEntityById(newId)!!
            commentDao.update(cur.copy(audioPath = rel))
        }
        return newId
    }

    suspend fun deleteComment(commentId: Long) {
        val entity = commentDao.getEntityById(commentId) ?: return
        database.withTransaction {
            commentDao.delete(entity)
            postDao.decrementCommentCount(entity.postId)
        }
        CommentAttachmentStorage.deleteForComment(context, commentId)
    }

    suspend fun updateComment(comment: CommentEntity) {
        commentDao.updateCommentContent(comment.id, comment.content)
    }

    /**
     * F-069: hide/unhide a comment; hidden comments fold to the bottom of the detail list until
     * restored. Hiding or restoring a comment also applies to all of its replies and sub-replies.
     */
    suspend fun setCommentHidden(commentId: Long, hidden: Boolean) {
        val target = commentDao.getEntityById(commentId) ?: return
        val postComments = commentDao.listEntitiesForPost(target.postId)
        val childrenByParent = postComments.groupBy { it.replyingToCommentId }
        val pending = ArrayDeque<Long>()
        val subtreeIds = mutableListOf<Long>()
        val visited = mutableSetOf(target.id)
        pending.add(target.id)
        while (pending.isNotEmpty()) {
            val id = pending.removeFirst()
            subtreeIds.add(id)
            childrenByParent[id].orEmpty().forEach { child ->
                if (visited.add(child.id)) pending.add(child.id)
            }
        }
        val hiddenAt = if (hidden) System.currentTimeMillis() else 0L
        database.withTransaction {
            subtreeIds.forEach { commentDao.setCommentHiddenAt(it, hiddenAt) }
        }
    }

    fun getPostsByIdentity(identityId: Long): Flow<List<PostWithIdentity>> =
        postDao.getPostsByIdentity(identityId)

    data class TimerRestoreResult(val reminders: Int, val schedules: Int)

    /**
     * Restores only timers (post reminders + identity schedules) from a JSON, ZIP or encrypted
     * auto-backup (`.pwb`) file into the current data, without touching posts or identities.
     * Backup rows are matched to current rows by content: posts by (createdAt, content),
     * identities by name. Existing timers are kept; duplicates are skipped.
     */
    suspend fun restoreTimersFromBackup(uri: Uri): TimerRestoreResult = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("cannot read backup")
        val text = when {
            bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'W'.code.toByte() &&
                bytes[2] == 'B'.code.toByte() -> String(com.pocketweibo.data.backup.AutoBackupCrypto.decrypt(bytes, context), Charsets.UTF_8)
            bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4b.toByte() -> {
                var found: String? = null
                java.util.zip.ZipInputStream(bytes.inputStream()).use { zis ->
                    var e = zis.nextEntry
                    while (e != null && found == null) {
                        if (ZipSafety.normalizeName(e.name) == "data.json") {
                            found = zis.readBytes().toString(Charsets.UTF_8)
                        }
                        e = zis.nextEntry
                    }
                }
                found ?: error("no data.json in ZIP")
            }
            else -> bytes.toString(Charsets.UTF_8)
        }
        val json = JSONObject(text.trim().trimStart('\uFEFF'))

        val currentPosts = postDao.getAllPosts().first()
            .associateBy({ it.createdAt to it.content }, { it.id })
        val backupPostIds = mutableMapOf<Long, Long>()
        json.optJSONArray("posts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                currentPosts[p.optLong("createdAt") to p.optString("content", "")]
                    ?.let { backupPostIds[p.optLong("id")] = it }
            }
        }
        val currentIdentities = identityDao.getAllIdentities().first()
            .groupBy { it.name }.mapValues { (_, v) -> v.first().id }
        val backupIdentityIds = mutableMapOf<Long, Long>()
        json.optJSONArray("identities")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                currentIdentities[o.optString("name")]?.let { backupIdentityIds[o.optLong("id")] = it }
            }
        }

        val result = database.withTransaction {
            TimerRestoreResult(
                reminders = json.optJSONArray("postReminders")
                    ?.let { backupCodec.insertRemindersFromJson(it) { id -> backupPostIds[id] } } ?: 0,
                schedules = json.optJSONArray("identitySchedules")
                    ?.let { backupCodec.insertSchedulesFromJson(it) { id -> backupIdentityIds[id] } } ?: 0
            )
        }
        rescheduleAllPostRemindersFromDb()
        identityDelegate.rescheduleAllIdentitySchedulesFromDb()
        for (row in postReminderDao.listAll()) {
            if (row.calendarEventId == null) reminderDelegate.syncReminderToCalendar(row.id, row.postId, row.fireAtMillis, row.repeatRule)
        }
        result
    }

    companion object {
        private val DRAFT_CONTENT = stringPreferencesKey("draft_content")
        private val DRAFT_IDENTITY_ID = longPreferencesKey("draft_identity_id")
    }

    suspend fun saveDraft(content: String, identityId: Long) {
        context.draftDataStore.edit { prefs ->
            prefs[DRAFT_CONTENT] = content
            prefs[DRAFT_IDENTITY_ID] = identityId
        }
    }

    suspend fun loadDraft(): Pair<String, Long>? {
        val prefs = context.draftDataStore.data.first()
        val content = prefs[DRAFT_CONTENT]
        val identityId = prefs[DRAFT_IDENTITY_ID]
        return if (content.isNullOrEmpty() || identityId == null) null else content to identityId
    }

    suspend fun clearDraft() {
        context.draftDataStore.edit { it.clear() }
    }


}
