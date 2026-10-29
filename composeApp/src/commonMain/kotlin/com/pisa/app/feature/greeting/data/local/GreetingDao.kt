package com.pisa.app.feature.greeting.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.pisa.app.core.sync.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
abstract class GreetingDao {

    @Query("SELECT * FROM greeting WHERE id = :id")
    abstract fun observe(id: Int): Flow<GreetingEntity?>

    @Query("SELECT * FROM greeting WHERE id = :id")
    abstract suspend fun get(id: Int): GreetingEntity?

    @Query("SELECT * FROM greeting WHERE syncStatus = :status")
    abstract suspend fun getByStatus(status: SyncStatus): List<GreetingEntity>

    @Upsert
    abstract suspend fun upsert(entity: GreetingEntity)

    /**
     * Marks the row as synced only if it is still the version that was pushed — a local edit made
     * while the push was in flight stays [SyncStatus.PENDING].
     */
    @Query("UPDATE greeting SET syncStatus = :synced WHERE id = :id AND message = :message AND syncStatus = :pending")
    abstract suspend fun markSynced(
        id: Int,
        message: String,
        synced: SyncStatus = SyncStatus.SYNCED,
        pending: SyncStatus = SyncStatus.PENDING,
    )

    /** Stores data pulled from the backend unless an unpushed local change exists (local wins). */
    @Transaction
    open suspend fun upsertIfNotPending(entity: GreetingEntity) {
        if (get(entity.id)?.syncStatus != SyncStatus.PENDING) upsert(entity)
    }
}
