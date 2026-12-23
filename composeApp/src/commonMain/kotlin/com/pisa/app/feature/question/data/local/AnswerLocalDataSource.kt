package com.pisa.app.feature.question.data.local

import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single

/** Local (Room) access for answers, the single source of truth the UI observes. */
interface AnswerLocalDataSource {
    fun observeAnswer(questionNumber: Int): Flow<AnswerDto?>

    fun observeAnswers(questionNumbers: List<Int>): Flow<List<AnswerDto>>

    suspend fun get(questionNumber: Int): AnswerDto?

    suspend fun upsert(answer: AnswerDto)

    /** Answers changed locally that were not pushed to the backend yet. */
    suspend fun getPending(): List<AnswerDto>

    /** Marks [answer] as synced, unless it was changed since (then it stays pending). */
    suspend fun markSynced(answer: AnswerDto)

    /** Stores answers pulled from the backend as synced; pending local answers are never overwritten. */
    suspend fun upsertSyncedIfNotPending(remote: List<AnswerDto>)

    /** Other users' published answers to the question as last pulled, newest first. */
    fun observePublishedAnswers(questionNumber: Int): Flow<List<PublishedAnswerDto>>

    /** Replaces the cached published answers of the question with [answers]. */
    suspend fun replacePublishedAnswers(questionNumber: Int, answers: List<PublishedAnswerDto>)
}

@Single
class RoomAnswerLocalDataSource(
    private val dao: AnswerDao,
    private val publishedDao: PublishedAnswerDao,
) : AnswerLocalDataSource {
    override fun observeAnswer(questionNumber: Int): Flow<AnswerDto?> = dao.observe(questionNumber)
    override fun observeAnswers(questionNumbers: List<Int>): Flow<List<AnswerDto>> = dao.observeAll(questionNumbers)
    override suspend fun get(questionNumber: Int): AnswerDto? = dao.get(questionNumber)
    override suspend fun upsert(answer: AnswerDto) = dao.upsert(answer)
    override suspend fun getPending(): List<AnswerDto> = dao.getPending()
    override suspend fun markSynced(answer: AnswerDto) =
        dao.markSynced(answer.questionNumber, answer.text, answer.updatedAtMillis, answer.status)

    override suspend fun upsertSyncedIfNotPending(remote: List<AnswerDto>) = dao.upsertSyncedIfNotPending(remote)

    override fun observePublishedAnswers(questionNumber: Int): Flow<List<PublishedAnswerDto>> =
        publishedDao.observe(questionNumber)

    override suspend fun replacePublishedAnswers(questionNumber: Int, answers: List<PublishedAnswerDto>) =
        publishedDao.replaceForQuestion(questionNumber, answers)
}
