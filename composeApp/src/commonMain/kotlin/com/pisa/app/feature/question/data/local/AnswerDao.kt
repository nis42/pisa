package com.pisa.app.feature.question.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import kotlinx.coroutines.flow.Flow

@Dao
abstract class AnswerDao {

    @Query("SELECT * FROM answer WHERE questionNumber = :questionNumber")
    abstract fun observe(questionNumber: Int): Flow<AnswerDto?>

    /** The stored answers to [questionNumbers]; numbers without an answer have no row. */
    @Query("SELECT * FROM answer WHERE questionNumber IN (:questionNumbers)")
    abstract fun observeAll(questionNumbers: List<Int>): Flow<List<AnswerDto>>

    @Query("SELECT * FROM answer WHERE questionNumber = :questionNumber")
    abstract suspend fun get(questionNumber: Int): AnswerDto?

    @Upsert
    abstract suspend fun upsert(answer: AnswerDto)

    /** Answers changed locally that the backend doesn't have yet. */
    @Query("SELECT * FROM answer WHERE syncStatus = 'PENDING'")
    abstract suspend fun getPending(): List<AnswerDto>

    /**
     * Marks the answer as synced, but only if it is still exactly the pushed version. If the user edited
     * it while the push was running, it stays [SyncStatus.PENDING] and is pushed again.
     */
    @Query(
        """
        UPDATE answer SET syncStatus = 'SYNCED'
        WHERE questionNumber = :questionNumber AND text = :text AND updatedAtMillis = :updatedAtMillis
          AND status = :status AND syncStatus = 'PENDING'
        """,
    )
    abstract suspend fun markSynced(questionNumber: Int, text: String, updatedAtMillis: Long, status: AnswerStatus)

    /**
     * Stores answers pulled from the backend as [SyncStatus.SYNCED]. An answer with unpushed local
     * changes is never overwritten; otherwise the newer one wins (last write wins).
     */
    @Transaction
    open suspend fun upsertSyncedIfNotPending(remote: List<AnswerDto>) {
        for (answer in remote) {
            val local = get(answer.questionNumber)
            val replaceable = local == null ||
                (local.syncStatus != SyncStatus.PENDING && answer.updatedAtMillis >= local.updatedAtMillis)
            if (replaceable) upsert(answer.copy(syncStatus = SyncStatus.SYNCED))
        }
    }
}
