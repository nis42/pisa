package com.pisa.app.feature.question.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import kotlinx.coroutines.flow.Flow

/** Answers per account ([AnswerDto.ownerId]); every query is limited to one owner. */
@Dao
abstract class AnswerDao {

    @Query("SELECT * FROM answer WHERE ownerId = :ownerId AND questionNumber = :questionNumber")
    abstract fun observe(ownerId: String, questionNumber: Int): Flow<AnswerDto?>

    /** The stored answers of [ownerId] to [questionNumbers]; numbers without an answer have no row. */
    @Query("SELECT * FROM answer WHERE ownerId = :ownerId AND questionNumber IN (:questionNumbers)")
    abstract fun observeAll(ownerId: String, questionNumbers: List<Int>): Flow<List<AnswerDto>>

    @Query("SELECT * FROM answer WHERE ownerId = :ownerId AND questionNumber = :questionNumber")
    abstract suspend fun get(ownerId: String, questionNumber: Int): AnswerDto?

    @Upsert
    abstract suspend fun upsert(answer: AnswerDto)

    /** Answers of [ownerId] changed locally that the backend doesn't have yet. */
    @Query("SELECT * FROM answer WHERE ownerId = :ownerId AND syncStatus = 'PENDING'")
    abstract suspend fun getPending(ownerId: String): List<AnswerDto>

    /**
     * Marks the answer as synced, but only if it is still exactly the pushed version. If the user edited
     * it while the push was running, it stays [SyncStatus.PENDING] and is pushed again.
     */
    @Query(
        """
        UPDATE answer SET syncStatus = 'SYNCED'
        WHERE ownerId = :ownerId AND questionNumber = :questionNumber AND text = :text
          AND updatedAtMillis = :updatedAtMillis AND status = :status AND syncStatus = 'PENDING'
        """,
    )
    abstract suspend fun markSynced(
        ownerId: String,
        questionNumber: Int,
        text: String,
        updatedAtMillis: Long,
        status: AnswerStatus,
    )

    /**
     * Stores answers pulled from the backend for [ownerId] as [SyncStatus.SYNCED]. An answer with unpushed
     * local changes is never overwritten; otherwise the newer one wins (last write wins).
     */
    @Transaction
    open suspend fun upsertSyncedIfNotPending(ownerId: String, remote: List<AnswerDto>) {
        for (answer in remote) {
            val local = get(ownerId, answer.questionNumber)
            val replaceable = local == null ||
                (local.syncStatus != SyncStatus.PENDING && answer.updatedAtMillis >= local.updatedAtMillis)
            if (replaceable) upsert(answer.copy(ownerId = ownerId, syncStatus = SyncStatus.SYNCED))
        }
    }

    @Query("SELECT * FROM answer WHERE ownerId = ''")
    abstract suspend fun getGuestAnswers(): List<AnswerDto>

    @Query("DELETE FROM answer WHERE ownerId = ''")
    abstract suspend fun deleteGuestAnswers()

    /**
     * Hands the answers written while signed out to the account [userId], marked for upload. Where the account
     * already has an answer to the same question, the newer one is kept.
     */
    @Transaction
    open suspend fun adoptGuestAnswers(userId: String) {
        for (guest in getGuestAnswers()) {
            val own = get(userId, guest.questionNumber)
            if (own == null || guest.updatedAtMillis > own.updatedAtMillis) {
                upsert(guest.copy(ownerId = userId, syncStatus = SyncStatus.PENDING))
            }
        }
        deleteGuestAnswers()
    }
}
