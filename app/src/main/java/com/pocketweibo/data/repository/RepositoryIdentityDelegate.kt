package com.pocketweibo.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.pocketweibo.data.local.AppDatabase
import com.pocketweibo.data.local.dao.IdentityDao
import com.pocketweibo.data.local.dao.IdentityScheduleDao
import com.pocketweibo.data.local.dao.IdentityScheduleWithIdentityName
import com.pocketweibo.data.local.entity.IdentityEntity
import com.pocketweibo.data.local.entity.IdentityScheduleEntity
import com.pocketweibo.data.AnonymousIdentity
import com.pocketweibo.data.backup.IdentityBatchCodec
import com.pocketweibo.data.backup.IdentityBatchImportOutcome
import com.pocketweibo.data.media.IdentityAvatarStorage
import com.pocketweibo.data.media.PostAttachmentStorage
import com.pocketweibo.reminder.IdentityScheduleAlarmScheduler
import com.pocketweibo.reminder.IdentityScheduleNextFire
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class RepositoryIdentityDelegate(
    private val database: AppDatabase,
    private val identityDao: IdentityDao,
    private val identityScheduleDao: IdentityScheduleDao,
    private val context: Context,
) {
    /** Serializes startup/compose bootstrap so concurrent callers never insert two sentinels. */
    private val anonymousBootstrapMutex = Mutex()
    suspend fun getIdentityById(id: Long): IdentityEntity? = identityDao.getIdentityById(id)

    suspend fun insertIdentity(identity: IdentityEntity): Long = withContext(Dispatchers.IO) {
        if (identity.id == 0L) {
            identityDao.insert(identity)
        } else {
            identityDao.update(identity)
            identity.id
        }
    }

    /** F-132: idempotent bootstrap for the constant anonymous posting account. */
    suspend fun ensureAnonymousIdentity(): Long = anonymousBootstrapMutex.withLock {
        withContext(Dispatchers.IO) {
            identityDao.findByName(AnonymousIdentity.NAME_KEY)?.id
                ?: identityDao.insert(AnonymousIdentity.entity())
        }
    }

    suspend fun updateIdentity(identity: IdentityEntity) = identityDao.update(identity)

    suspend fun clearCustomAvatar(identityId: Long) = identityDao.clearCustomAvatar(identityId)

    /**
     * Inserts or replaces [identity], then optionally writes a gallery [pickedAvatarUri] into
     * [IdentityAvatarStorage] or removes stored custom art when [deleteCustomAvatar] is true.
     */
    suspend fun saveIdentityWithAvatarOptions(
        identity: IdentityEntity,
        pickedAvatarUri: Uri?,
        deleteCustomAvatar: Boolean
    ): Long = withContext(Dispatchers.IO) {
        val customForRow = when {
            pickedAvatarUri != null -> null
            deleteCustomAvatar -> null
            else -> identity.customAvatarUri
        }
        val toSave = identity.copy(customAvatarUri = customForRow)
        val rowId = if (toSave.id == 0L) {
            identityDao.insert(toSave)
        } else {
            identityDao.update(toSave)
            toSave.id
        }

        if (pickedAvatarUri != null) {
            if (writePickerToIdentityAvatar(rowId, pickedAvatarUri)) {
                val rel = IdentityAvatarStorage.relativePath(rowId)
                val cur = identityDao.getIdentityById(rowId) ?: return@withContext rowId
                identityDao.update(cur.copy(customAvatarUri = rel))
            }
        } else if (deleteCustomAvatar) {
            IdentityAvatarStorage.deleteForIdentity(context, rowId)
        }
        rowId
    }

    private suspend fun writePickerToIdentityAvatar(identityId: Long, source: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val prepared = PostAttachmentStorage.prepareOneGalleryImage(
                context,
                source,
                storeOriginalQuality = false
            ) ?: return@withContext false
            try {
                val rel = IdentityAvatarStorage.relativePath(identityId)
                val dest = IdentityAvatarStorage.fileForRelativePath(context, rel)
                dest.parentFile?.mkdirs()
                if (dest.exists()) dest.delete()
                prepared.copyTo(dest, overwrite = true)
                dest.isFile && dest.length() > 0L
            } finally {
                if (prepared.exists()) prepared.delete()
            }
        }

    suspend fun exportIdentitiesJson(): String = withContext(Dispatchers.IO) {
        IdentityBatchCodec.encode(identityDao.getAllIdentities().first())
    }

    /**
     * F-111: batch import identities from JSON. Skips blank/invalid rows and duplicate names
     * (case-insensitive); inserts new rows inside one transaction, activating the first row when
     * no identity existed before. Never uses REPLACE.
     */
    suspend fun importIdentitiesFromJson(raw: String): IdentityBatchImportOutcome =
        withContext(Dispatchers.IO) {
            val parsed = IdentityBatchCodec.decode(raw)
                ?: return@withContext IdentityBatchImportOutcome(0, 0, valid = false)
            var imported = 0
            var skipped = parsed.skipped
            database.withTransaction {
                val existing = identityDao.getAllIdentities().first()
                    .map { it.name.trim().lowercase() }
                    .toMutableSet()
                val hadAny = existing.isNotEmpty()
                for (identity in parsed.identities) {
                    val key = identity.name.trim().lowercase()
                    if (key in existing) {
                        skipped++
                        continue
                    }
                    val toInsert = if (!hadAny && imported == 0) {
                        identity.copy(isActive = true)
                    } else {
                        identity
                    }
                    identityDao.insert(toInsert)
                    existing.add(key)
                    imported++
                }
            }
            IdentityBatchImportOutcome(imported, skipped)
        }

    suspend fun deleteIdentity(identity: IdentityEntity) = withContext(Dispatchers.IO) {
        if (AnonymousIdentity.isAnonymous(identity.name)) return@withContext
        val wasActive = identity.isActive
        // REVIEW-3 §2.1: delete + active reassignment commit together; the file goes after commit.
        database.withTransaction {
            identityDao.delete(identity)
            if (wasActive) {
                identityDao.deactivateAll()
                identityDao.firstUserIdentityId(AnonymousIdentity.NAME_KEY)?.let {
                    identityDao.activate(it, AnonymousIdentity.NAME_KEY)
                }
            }
        }
        IdentityAvatarStorage.deleteForIdentity(context, identity.id)
    }

    suspend fun setActiveIdentity(id: Long) {
        // REVIEW-3 §2.1: never observable with zero active identities.
        database.withTransaction {
            val target = identityDao.getIdentityById(id)
            if (target == null || AnonymousIdentity.isAnonymous(target.name)) return@withTransaction
            identityDao.deactivateAll()
            identityDao.activate(id, AnonymousIdentity.NAME_KEY)
        }
    }

    /**
     * Heals an existing install or restored backup where only the zen sentinel remained active:
     * re-activates the last identity used for a post (else the newest user-managed identity),
     * and clears the sentinel's active flag.
     */
    suspend fun ensureHealthyActiveIdentity() = withContext(Dispatchers.IO) {
        val anon = AnonymousIdentity.NAME_KEY
        database.withTransaction {
            if (identityDao.getActiveIdentity(anon).first() != null) return@withTransaction
            identityDao.deactivateAll()
            val restored = identityDao.mostRecentlyUsedUserIdentityId(anon)
                ?: identityDao.firstUserIdentityId(anon)
            if (restored != null) identityDao.activate(restored, anon)
        }
    }

    fun observeIdentitySchedules(): Flow<List<IdentityScheduleWithIdentityName>> =
        identityScheduleDao.observeAll()

    suspend fun insertIdentitySchedule(schedule: IdentityScheduleEntity): Long {
        val newId = identityScheduleDao.insert(schedule)
        val next = IdentityScheduleNextFire.computeNext(
            schedule.hour, schedule.minute, schedule.daysOfWeek
        )
        IdentityScheduleAlarmScheduler.scheduleNext(context, newId, next)
        return newId
    }

    suspend fun updateIdentitySchedule(schedule: IdentityScheduleEntity) {
        identityScheduleDao.update(schedule)
        if (schedule.enabled) {
            val next = IdentityScheduleNextFire.computeNext(
                schedule.hour, schedule.minute, schedule.daysOfWeek
            )
            IdentityScheduleAlarmScheduler.scheduleNext(context, schedule.id, next)
        } else {
            IdentityScheduleAlarmScheduler.cancel(context, schedule.id)
        }
    }

    suspend fun deleteIdentitySchedule(scheduleId: Long) {
        IdentityScheduleAlarmScheduler.cancel(context, scheduleId)
        identityScheduleDao.deleteById(scheduleId)
    }

    suspend fun setIdentityScheduleEnabled(scheduleId: Long, enabled: Boolean) {
        identityScheduleDao.setEnabled(scheduleId, enabled)
        if (enabled) {
            val row = identityScheduleDao.getById(scheduleId) ?: return
            val next = IdentityScheduleNextFire.computeNext(
                row.hour, row.minute, row.daysOfWeek
            )
            IdentityScheduleAlarmScheduler.scheduleNext(context, scheduleId, next)
        } else {
            IdentityScheduleAlarmScheduler.cancel(context, scheduleId)
        }
    }

    suspend fun rescheduleAllIdentitySchedulesFromDb() {
        val rows = identityScheduleDao.listEnabled()
        for (r in rows) {
            val next = IdentityScheduleNextFire.computeNext(
                r.hour, r.minute, r.daysOfWeek
            )
            IdentityScheduleAlarmScheduler.scheduleNext(context, r.id, next)
        }
    }
}
