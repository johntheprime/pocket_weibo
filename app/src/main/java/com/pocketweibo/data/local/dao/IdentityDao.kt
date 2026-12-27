package com.pocketweibo.data.local.dao

import androidx.room.*
import com.pocketweibo.data.local.entity.IdentityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IdentityDao {
    @Query("SELECT * FROM identities ORDER BY createdAt DESC")
    fun getAllIdentities(): Flow<List<IdentityEntity>>

    /** Excludes the zen posting sentinel so it can never be observed as the user's active identity. */
    @Query("SELECT * FROM identities WHERE isActive = 1 AND name != :excludedName LIMIT 1")
    fun getActiveIdentity(excludedName: String): Flow<IdentityEntity?>

    @Query("SELECT * FROM identities WHERE id = :id")
    suspend fun getIdentityById(id: Long): IdentityEntity?

    @Query("SELECT * FROM identities WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): IdentityEntity?

    /** New row only ([IdentityEntity.id] = 0 for auto id). Never use REPLACE on this table: SQLite deletes the old row first and can orphan linked rows unpredictably. */
    @Query("SELECT id FROM identities")
    suspend fun listAllIds(): List<Long>

    @Insert
    suspend fun insert(identity: IdentityEntity): Long

    @Update
    suspend fun update(identity: IdentityEntity)

    @Delete
    suspend fun delete(identity: IdentityEntity)

    @Query("UPDATE identities SET isActive = 0")
    suspend fun deactivateAll()

    @Query("UPDATE identities SET isActive = 1 WHERE id = :id AND name != :excludedName")
    suspend fun activate(id: Long, excludedName: String)

    @Query("""SELECT i.id FROM identities i
        INNER JOIN posts p ON p.identityId = i.id
        WHERE i.name != :excludedName
        ORDER BY p.createdAt DESC LIMIT 1""")
    suspend fun mostRecentlyUsedUserIdentityId(excludedName: String): Long?

    @Query("SELECT id FROM identities WHERE name != :excludedName ORDER BY createdAt DESC LIMIT 1")
    suspend fun firstUserIdentityId(excludedName: String): Long?

    @Query("UPDATE identities SET customAvatarUri = NULL WHERE id = :id")
    suspend fun clearCustomAvatar(id: Long)

    @Query("DELETE FROM identities")
    suspend fun deleteAll()

    @Query("SELECT * FROM identities ORDER BY createdAt ASC LIMIT 1")
    suspend fun getFirstIdentityByCreatedAt(): IdentityEntity?
}
