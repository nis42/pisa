package com.pisa.app.feature.question.data.local

import com.pisa.app.feature.question.domain.entity.ReportReason
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single

/**
 * Local (Room) access for answers, the single source of truth the UI observes. Answers are stored per
 * account ([AnswerDto.ownerId], [AnswerDto.GUEST_OWNER] while signed out); every call names the owner.
 */
interface AnswerLocalDataSource {
    fun observeAnswer(ownerId: String, questionNumber: Int): Flow<AnswerDto?>

    fun observeAnswers(ownerId: String, questionNumbers: List<Int>): Flow<List<AnswerDto>>

    suspend fun get(ownerId: String, questionNumber: Int): AnswerDto?

    /** Stores [answer] under its [AnswerDto.ownerId]. */
    suspend fun upsert(answer: AnswerDto)

    /** Answers of [ownerId] changed locally that were not pushed to the backend yet. */
    suspend fun getPending(ownerId: String): List<AnswerDto>

    /** Marks [answer] as synced, unless it was changed since (then it stays pending). */
    suspend fun markSynced(answer: AnswerDto)

    /** Stores answers pulled for [ownerId] as synced; pending local answers are never overwritten. */
    suspend fun upsertSyncedIfNotPending(ownerId: String, remote: List<AnswerDto>)

    /** Hands the answers written while signed out to [userId] (newer wins per question), marked for upload. */
    suspend fun adoptGuestAnswers(userId: String)

    /** Other users' published answers to the question as last pulled, newest first. */
    fun observePublishedAnswers(questionNumber: Int): Flow<List<PublishedAnswerDto>>

    /** Replaces the cached published answers of the question with [answers]. */
    suspend fun replacePublishedAnswers(questionNumber: Int, answers: List<PublishedAnswerDto>)

    /** Marks the cached published answer of [authorId] to the question as reported by the user (a first report stays). */
    suspend fun markPublishedAnswerReported(questionNumber: Int, authorId: String, reason: ReportReason, comment: String?)

    /** How many published answers each question has, as last pulled; questions without any are left out. */
    fun observePublishedAnswerCounts(): Flow<List<PublishedAnswerCountDto>>

    /** Replaces all cached counts with [counts]. */
    suspend fun replacePublishedAnswerCounts(counts: List<PublishedAnswerCountDto>)
}

@Single
class RoomAnswerLocalDataSource(
    private val dao: AnswerDao,
    private val publishedDao: PublishedAnswerDao,
    private val countDao: PublishedAnswerCountDao,
) : AnswerLocalDataSource {
    override fun observeAnswer(ownerId: String, questionNumber: Int): Flow<AnswerDto?> =
        dao.observe(ownerId, questionNumber)

    override fun observeAnswers(ownerId: String, questionNumbers: List<Int>): Flow<List<AnswerDto>> =
        dao.observeAll(ownerId, questionNumbers)

    override suspend fun get(ownerId: String, questionNumber: Int): AnswerDto? = dao.get(ownerId, questionNumber)
    override suspend fun upsert(answer: AnswerDto) = dao.upsert(answer)
    override suspend fun getPending(ownerId: String): List<AnswerDto> = dao.getPending(ownerId)
    override suspend fun markSynced(answer: AnswerDto) =
        dao.markSynced(answer.ownerId, answer.questionNumber, answer.text, answer.updatedAtMillis, answer.status)

    override suspend fun upsertSyncedIfNotPending(ownerId: String, remote: List<AnswerDto>) =
        dao.upsertSyncedIfNotPending(ownerId, remote)

    override suspend fun adoptGuestAnswers(userId: String) = dao.adoptGuestAnswers(userId)

    override fun observePublishedAnswers(questionNumber: Int): Flow<List<PublishedAnswerDto>> =
        publishedDao.observe(questionNumber)

    override suspend fun replacePublishedAnswers(questionNumber: Int, answers: List<PublishedAnswerDto>) =
        publishedDao.replaceForQuestion(questionNumber, answers)

    override suspend fun markPublishedAnswerReported(
        questionNumber: Int,
        authorId: String,
        reason: ReportReason,
        comment: String?,
    ) = publishedDao.markReported(questionNumber, authorId, reason, comment)

    override fun observePublishedAnswerCounts(): Flow<List<PublishedAnswerCountDto>> = countDao.observeAll()

    override suspend fun replacePublishedAnswerCounts(counts: List<PublishedAnswerCountDto>) = countDao.replaceAll(counts)
}
