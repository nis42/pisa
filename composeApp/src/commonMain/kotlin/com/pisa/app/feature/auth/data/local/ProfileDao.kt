package com.pisa.app.feature.auth.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.pisa.app.core.sync.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProfileDao {

    @Query("SELECT * FROM profile WHERE userId = :userId")
    abstract fun observe(userId: String): Flow<ProfileDto?>

    @Query("SELECT * FROM profile WHERE userId = :userId")
    abstract suspend fun get(userId: String): ProfileDto?

    @Upsert
    abstract suspend fun upsert(profile: ProfileDto)

    /** Marks the profile as synced, but only if it is still exactly the pushed version. */
    @Query(
        """
        UPDATE profile SET syncStatus = 'SYNCED'
        WHERE userId = :userId AND displayName IS :displayName
          AND publishAnswersByDefault = :publishAnswersByDefault AND updatedAtMillis = :updatedAtMillis
          AND syncStatus = 'PENDING'
        """,
    )
    abstract suspend fun markSynced(
        userId: String,
        displayName: String?,
        publishAnswersByDefault: Boolean,
        updatedAtMillis: Long,
    )

    /** Stores a pulled profile as synced, unless the local one has unpushed changes or is newer. */
    @Transaction
    open suspend fun upsertSyncedIfNotPending(remote: ProfileDto) {
        val local = get(remote.userId)
        val replaceable = local == null ||
            (local.syncStatus != SyncStatus.PENDING && remote.updatedAtMillis >= local.updatedAtMillis)
        if (replaceable) upsert(remote.copy(syncStatus = SyncStatus.SYNCED))
    }
}
