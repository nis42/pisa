package com.pisa.app.feature.question.data.local

import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single

/** Local (Room) access for answers, the single source of truth the UI observes. */
interface AnswerLocalDataSource {
    fun observeAnswer(questionNumber: Int): Flow<AnswerDto?>

    fun observeAnswers(questionNumbers: List<Int>): Flow<List<AnswerDto>>

    suspend fun upsert(answer: AnswerDto)

    /** Answers changed locally that were not pushed to the backend yet. */
    suspend fun getPending(): List<AnswerDto>

    /** Marks [answer] as synced, unless it was changed since (then it stays pending). */
    suspend fun markSynced(answer: AnswerDto)

    /** Stores answers pulled from the backend as synced; pending local answers are never overwritten. */
    suspend fun upsertSyncedIfNotPending(remote: List<AnswerDto>)
}

@Single
class RoomAnswerLocalDataSource(
    private val dao: AnswerDao,
) : AnswerLocalDataSource {
    override fun observeAnswer(questionNumber: Int): Flow<AnswerDto?> = dao.observe(questionNumber)
    override fun observeAnswers(questionNumbers: List<Int>): Flow<List<AnswerDto>> = dao.observeAll(questionNumbers)
    override suspend fun upsert(answer: AnswerDto) = dao.upsert(answer)
    override suspend fun getPending(): List<AnswerDto> = dao.getPending()
    override suspend fun markSynced(answer: AnswerDto) =
        dao.markSynced(answer.questionNumber, answer.text, answer.updatedAtMillis)

    override suspend fun upsertSyncedIfNotPending(remote: List<AnswerDto>) = dao.upsertSyncedIfNotPending(remote)
}
