package com.pocketweibo.data.repository

import android.content.Context
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.backup.AvatarCatalog
import com.pocketweibo.data.local.dao.IdentityScheduleDao
import com.pocketweibo.data.local.dao.CommentDao
import com.pocketweibo.data.local.dao.IdentityDao
import com.pocketweibo.data.local.dao.PostDao
import com.pocketweibo.data.local.dao.PostReminderDao
import com.pocketweibo.data.local.dao.PostReminderFiringDao
import com.pocketweibo.data.local.dao.TopicDao
import com.pocketweibo.data.local.entity.CommentEntity
import com.pocketweibo.data.local.entity.Gender
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.local.entity.IdentityScheduleEntity
import com.pocketweibo.data.local.entity.PostEntity
import com.pocketweibo.data.local.entity.PostReminderEntity
import com.pocketweibo.data.local.entity.PostReminderFiringEntity
import com.pocketweibo.data.media.CommentAttachmentStorage
import com.pocketweibo.data.media.IdentityAvatarStorage
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.reminder.PostReminderAlarmScheduler
import com.pocketweibo.reminder.PostReminderCalendarSync
import com.pocketweibo.reminder.ReminderRepeatRule
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import com.pocketweibo.reminder.IdentityScheduleAlarmScheduler

internal class BackupImportCodec(
    internal val context: Context,
    internal val identityDao: IdentityDao,
    internal val identityScheduleDao: IdentityScheduleDao,
    internal val postDao: PostDao,
    internal val commentDao: CommentDao,
    internal val postReminderDao: PostReminderDao,
    internal val postReminderFiringDao: PostReminderFiringDao,
    internal val topicDao: TopicDao,
) {
    internal fun identityFromJson(identityJson: JSONObject, id: Long): IdentityEntity {
        val birthYear = when {
            !identityJson.has("birthYear") || identityJson.isNull("birthYear") -> null
            else -> identityJson.optInt("birthYear")
        }
        val deathYear = when {
            !identityJson.has("deathYear") || identityJson.isNull("deathYear") -> null
            else -> identityJson.optInt("deathYear")
        }
        val name = identityJson.getString("name")
        return IdentityEntity(
            id = id,
            name = name,
            avatarResName = AvatarCatalog.normalizeResName(
                identityJson.optString("avatarResName", AvatarCatalog.DEFAULT_AVATAR_RES)
            ),
            customAvatarUri = identityJson.optString("customAvatarUri", "").takeIf { it.isNotBlank() },
            nationality = identityJson.optString("nationality", ""),
            gender = when (identityJson.optString("gender", "").uppercase(Locale.US)) {
                "MALE" -> Gender.MALE
                "FEMALE" -> Gender.FEMALE
                else -> Gender.OTHER
            },
            birthYear = birthYear,
            deathYear = deathYear,
            occupation = identityJson.optString("occupation", ""),
            motto = identityJson.optString("motto", ""),
            famousWork = identityJson.optString("famousWork", ""),
            bio = identityJson.optString("bio", ""),
            isActive = !AnonymousIdentity.isAnonymous(name) &&
                identityJson.optBoolean("isActive", false)
        )
    }

    internal fun postFromJson(
        postJson: JSONObject,
        id: Long,
        imageUrisOverride: String? = null,
        audioPathOverride: String? = null,
        identityId: Long? = null,
        useIdentityFromJson: Boolean = true
    ): PostEntity {
        val resolvedIdentityId = if (useIdentityFromJson) {
            when {
                postJson.isNull("identityId") -> null
                else -> postJson.getLong("identityId")
            }
        } else {
            identityId
        }
        return PostEntity(
            id = id,
            identityId = resolvedIdentityId,
            content = postJson.optString("content", ""),
            imageUris = imageUrisOverride ?: postJson.optString("imageUris", ""),
            audioPath = audioPathOverride ?: postJson.optString("audioPath", ""),
            extrasJson = postJson.optString("extrasJson", "{}"),
            createdAt = postJson.getLong("createdAt"),
            likeCount = postJson.optInt("likeCount", 0),
            commentCount = postJson.optInt("commentCount", 0),
            isLiked = postJson.optBoolean("isLiked", false),
            isPinned = postJson.optBoolean("isPinned", false),
            todoDoneAt = when {
                !postJson.has("todoDoneAt") || postJson.isNull("todoDoneAt") -> null
                else -> postJson.getLong("todoDoneAt")
            }
        )
    }

    // ---- Timers in backups: post reminders + identity schedules ----

    internal fun restoredFireAt(fireAt: Long, rule: String, now: Long): Long? {
        if (fireAt > now) return fireAt
        if (!ReminderRepeatRule.isRepeating(rule)) return null
        var next: Long = fireAt
        var guard = 0
        while (next <= now && guard++ < 5000) {
            next = ReminderRepeatRule.computeNextFireAfter(next, rule) ?: return null
        }
        return next.takeIf { it > now }
    }

    /** Inserts reminders from [arr], mapping backup post ids through [postIdMap]. Returns count. */
    internal suspend fun insertRemindersFromJson(arr: JSONArray, postIdMap: (Long) -> Long?): Int {
        val now = System.currentTimeMillis()
        var n = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val postId = postIdMap(o.optLong("postId", -1L)) ?: continue
            val rule = o.optString("repeatRule", ReminderRepeatRule.NONE)
            val fireAt = restoredFireAt(o.optLong("fireAtMillis", 0L), rule, now) ?: continue
            if (postReminderDao.listForPost(postId).isNotEmpty()) continue // one reminder per post
            postReminderDao.insert(PostReminderEntity(postId = postId, fireAtMillis = fireAt, repeatRule = rule))
            n++
        }
        return n
    }

    /** Inserts identity schedules from [arr], mapping identity ids through [identityIdMap]. Returns count. */
    internal suspend fun insertSchedulesFromJson(arr: JSONArray, identityIdMap: (Long) -> Long?): Int {
        val existing = identityScheduleDao.listAll()
            .map { Triple(it.identityId, it.hour * 60 + it.minute, it.daysOfWeek) }.toMutableSet()
        var n = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val identityId = identityIdMap(o.optLong("identityId", -1L)) ?: continue
            val hour = o.optInt("hour", -1)
            val minute = o.optInt("minute", -1)
            if (hour !in 0..23 || minute !in 0..59) continue
            val days = o.optString("daysOfWeek", "")
            if (!existing.add(Triple(identityId, hour * 60 + minute, days))) continue
            identityScheduleDao.insert(
                IdentityScheduleEntity(
                    identityId = identityId, hour = hour, minute = minute,
                    daysOfWeek = days, enabled = o.optBoolean("enabled", true)
                )
            )
            n++
        }
        return n
    }

    internal fun firingFromJson(json: JSONObject, id: Long, postId: Long): PostReminderFiringEntity {
        val scheduledFor = when {
            json.has("scheduledForMillis") && !json.isNull("scheduledForMillis") ->
                json.getLong("scheduledForMillis")
            else -> json.getLong("firedAtMillis")
        }
        return PostReminderFiringEntity(
            id = id,
            postId = postId,
            reminderId = when {
                !json.has("reminderId") || json.isNull("reminderId") -> null
                else -> json.getLong("reminderId")
            },
            scheduledForMillis = scheduledFor,
            firedAtMillis = json.getLong("firedAtMillis"),
            repeatRule = json.optString("repeatRule", ReminderRepeatRule.NONE)
        )
    }

    internal fun mergeStagingAudio(
        stagingRoot: File,
        oldPostId: Long,
        newPostId: Long,
        audioPath: String,
    ): String {
        val t = audioPath.trim().replace('\\', '/').trimStart('/')
        if (t.isEmpty()) return ""
        val prefix = "${PostAttachmentStorage.REL_ROOT}/$oldPostId/"
        val newPrefix = "${PostAttachmentStorage.REL_ROOT}/$newPostId/"
        val newRel = if (t.startsWith(prefix)) {
            newPrefix + t.removePrefix(prefix)
        } else {
            t
        }
        val src = File(stagingRoot, t)
        if (!src.isFile) return ""
        val dst = PostAttachmentStorage.fileForRelativePath(context, newRel)
        dst.parentFile?.mkdirs()
        return try {
            src.copyTo(dst, overwrite = true)
            if (dst.isFile && dst.length() > 0L) newRel else ""
        } catch (_: Exception) {
            ""
        }
    }

    internal fun mergeStagingAttachments(
        stagingRoot: File,
        oldPostId: Long,
        newPostId: Long,
        imageUrisField: String
    ): String {
        val oldPaths = PostAttachmentStorage.parseStoredPaths(imageUrisField)
        if (oldPaths.isEmpty()) return ""
        val prefix = "${PostAttachmentStorage.REL_ROOT}/$oldPostId/"
        val newPrefix = "${PostAttachmentStorage.REL_ROOT}/$newPostId/"
        val kept = mutableListOf<String>()
        for (rel in oldPaths) {
            val newRel = if (rel.startsWith(prefix)) {
                newPrefix + rel.removePrefix(prefix)
            } else {
                rel
            }
            val src = File(stagingRoot, rel)
            if (src.isFile) {
                val dst = PostAttachmentStorage.fileForRelativePath(context, newRel)
                dst.parentFile?.mkdirs()
                src.copyTo(dst, overwrite = true)
                kept.add(newRel)
            }
        }
        return if (kept.isEmpty()) "" else PostAttachmentStorage.serializePaths(kept)
    }

    internal fun mergeStagingCommentAudio(
        stagingRoot: File,
        oldCommentId: Long,
        newCommentId: Long,
        audioPath: String,
    ): String {
        val t = audioPath.trim().replace('\\', '/').trimStart('/')
        if (t.isEmpty()) return ""
        val prefix = "${CommentAttachmentStorage.REL_ROOT}/$oldCommentId/"
        val newPrefix = "${CommentAttachmentStorage.REL_ROOT}/$newCommentId/"
        val newRel = if (t.startsWith(prefix)) {
            newPrefix + t.removePrefix(prefix)
        } else {
            t
        }
        val src = File(stagingRoot, t)
        if (!src.isFile) return ""
        val dst = CommentAttachmentStorage.fileForRelativePath(context, newRel)
        dst.parentFile?.mkdirs()
        return try {
            src.copyTo(dst, overwrite = true)
            if (dst.isFile && dst.length() > 0L) newRel else ""
        } catch (_: Exception) {
            ""
        }
    }

    internal fun commentFromJson(
        commentJson: JSONObject,
        id: Long,
        postId: Long? = null,
        identityId: Long? = null,
        useFixedPostAndIdentity: Boolean = false,
        replyingToCommentId: Long? = null,
        useExplicitReplying: Boolean = false,
        audioPathOverride: String? = null,
    ): CommentEntity {
        val resolvedPostId = if (useFixedPostAndIdentity) postId!! else commentJson.getLong("postId")
        val resolvedIdentityId = if (useFixedPostAndIdentity) {
            identityId
        } else {
            when {
                commentJson.isNull("identityId") -> null
                else -> commentJson.getLong("identityId")
            }
        }
        val replying = if (useExplicitReplying) {
            replyingToCommentId
        } else {
            when {
                !commentJson.has("replyingToCommentId") || commentJson.isNull("replyingToCommentId") -> null
                else -> commentJson.getLong("replyingToCommentId")
            }
        }
        val audioPath = audioPathOverride ?: commentJson.optString("audioPath", "")
        return CommentEntity(
            id = id,
            postId = resolvedPostId,
            identityId = resolvedIdentityId,
            content = commentJson.optString("content", ""),
            audioPath = audioPath,
            createdAt = commentJson.getLong("createdAt"),
            replyingToCommentId = replying,
            likeCount = commentJson.optInt("likeCount", 0),
            likedBy = commentJson.optString("likedBy", ""),
            hiddenAt = commentJson.optLong("hiddenAt", 0L)
        )
    }

    /** Alarms and calendar events that belonged to rows removed by [clearAllRows]. */
    internal class ClearSideEffects(
        val reminders: List<PostReminderEntity>,
        val scheduleIds: List<Long>
    )

    /** Deletes all rows (no files, alarms or calendar events); safe inside a transaction. */
    internal suspend fun clearAllRows(): ClearSideEffects {
        val effects = ClearSideEffects(
            reminders = postReminderDao.listAll(),
            scheduleIds = identityScheduleDao.listEnabled().map { it.id }
        )
        commentDao.deleteAll()
        postReminderFiringDao.deleteAll()
        topicDao.clearAllAliases()
        topicDao.clearAllExclusions()
        postDao.deleteAll()
        identityDao.deleteAll()
        return effects
    }

    /** BUG-003: cancel alarms and calendar mirrors of cleared rows so nothing fires afterwards. */
    internal fun applyClearSideEffects(effects: ClearSideEffects) {
        for (row in effects.reminders) {
            PostReminderAlarmScheduler.cancel(context, row.id, row.postId)
            row.calendarEventId?.let { PostReminderCalendarSync.deleteEvent(context, it) }
        }
        for (id in effects.scheduleIds) IdentityScheduleAlarmScheduler.cancel(context, id)
    }

    internal fun mergeStagingIdentityAvatar(
        stagingRoot: File,
        oldRelative: String,
        newIdentityId: Long
    ): Boolean {
        val norm = oldRelative.replace('\\', '/').trimStart('/')
        val src = File(stagingRoot, norm)
        if (!src.isFile) return false
        val dest = IdentityAvatarStorage.fileForRelativePath(
            context,
            IdentityAvatarStorage.relativePath(newIdentityId)
        )
        dest.parentFile?.mkdirs()
        return try {
            src.copyTo(dest, overwrite = true)
            dest.isFile && dest.length() > 0L
        } catch (_: Exception) {
            false
        }
    }
}
