package com.pisa.app.feature.question.fake

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.local.AnswerLocalDataSource
import com.pisa.app.feature.question.data.local.PublishedAnswerCountDto
import com.pisa.app.feature.question.data.local.PublishedAnswerDto
import com.pisa.app.feature.question.domain.entity.ReportReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Primary key of a local answer, like the table's (ownerId, questionNumber). */
data class AnswerKey(val ownerId: String, val questionNumber: Int)

/**
 * Mirrors the DAOs: one row per account and question, upsert replaces it, pending rows win over pulls, and
 * guest answers are adopted by an account (newer wins per question).
 */
class FakeAnswerLocalDataSource(
    initial: List<AnswerDto> = emptyList(),
) : AnswerLocalDataSource {
    val answers = MutableStateFlow(initial.associateBy { it.key })

    /** Cached published answers of other users, by question number. */
    val published = MutableStateFlow<Map<Int, List<PublishedAnswerDto>>>(emptyMap())

    /** Cached published answer counts, replaced as a whole like the table. */
    val publishedCounts = MutableStateFlow<List<PublishedAnswerCountDto>>(emptyList())

    /** When set, [upsert] throws it, e.g. to simulate a failing database write. */
    var upsertError: Exception? = null

    /** Runs right before [markSynced] looks at the row, so tests can simulate an edit during a push. */
    var beforeMarkSynced: (() -> Unit)? = null

    /** Stores [rows] under their own owner, replacing rows with the same key. */
    fun put(vararg rows: AnswerDto) {
        answers.value = answers.value + rows.associateBy { it.key }
    }

    /** The stored answer of [ownerId] to [questionNumber], or `null`. */
    fun stored(ownerId: String, questionNumber: Int): AnswerDto? = answers.value[AnswerKey(ownerId, questionNumber)]

    override fun observeAnswer(ownerId: String, questionNumber: Int): Flow<AnswerDto?> =
        answers.map { it[AnswerKey(ownerId, questionNumber)] }

    override fun observeAnswers(ownerId: String, questionNumbers: List<Int>): Flow<List<AnswerDto>> =
        answers.map { all -> questionNumbers.mapNotNull { all[AnswerKey(ownerId, it)] } }

    override suspend fun get(ownerId: String, questionNumber: Int): AnswerDto? = stored(ownerId, questionNumber)

    override suspend fun upsert(answer: AnswerDto) {
        upsertError?.let { throw it }
        put(answer)
    }

    override suspend fun getPending(ownerId: String): List<AnswerDto> =
        answers.value.values.filter { it.ownerId == ownerId && it.syncStatus == SyncStatus.PENDING }

    // Conditional like the DAO: only if the row is still exactly the pushed version.
    override suspend fun markSynced(answer: AnswerDto) {
        beforeMarkSynced?.invoke()
        val current = answers.value[answer.key] ?: return
        if (current.text == answer.text &&
            current.updatedAtMillis == answer.updatedAtMillis &&
            current.status == answer.status &&
            current.syncStatus == SyncStatus.PENDING
        ) {
            put(current.copy(syncStatus = SyncStatus.SYNCED))
        }
    }

    override suspend fun upsertSyncedIfNotPending(ownerId: String, remote: List<AnswerDto>) {
        for (answer in remote) {
            val local = stored(ownerId, answer.questionNumber)
            val replaceable = local == null ||
                (local.syncStatus != SyncStatus.PENDING && answer.updatedAtMillis >= local.updatedAtMillis)
            if (replaceable) put(answer.copy(ownerId = ownerId, syncStatus = SyncStatus.SYNCED))
        }
    }

    override suspend fun adoptGuestAnswers(userId: String) {
        val guests = answers.value.values.filter { it.ownerId == AnswerDto.GUEST_OWNER }
        for (guest in guests) {
            val own = stored(userId, guest.questionNumber)
            if (own == null || guest.updatedAtMillis > own.updatedAtMillis) {
                put(guest.copy(ownerId = userId, syncStatus = SyncStatus.PENDING))
            }
        }
        answers.value = answers.value.filterKeys { it.ownerId != AnswerDto.GUEST_OWNER }
    }

    // Newest first, like the DAO query.
    override fun observePublishedAnswers(questionNumber: Int): Flow<List<PublishedAnswerDto>> =
        published.map { all -> all[questionNumber].orEmpty().sortedByDescending { it.updatedAtMillis } }

    override suspend fun replacePublishedAnswers(questionNumber: Int, answers: List<PublishedAnswerDto>) {
        published.value = published.value + (questionNumber to answers)
    }

    // Like the DAO: only an answer not reported yet is marked, so a first report stays.
    override suspend fun markPublishedAnswerReported(
        questionNumber: Int,
        authorId: String,
        reason: ReportReason,
        comment: String?,
    ) {
        val marked = published.value[questionNumber].orEmpty().map {
            if (it.authorId == authorId && it.myReportReason == null) {
                it.copy(myReportReason = reason, myReportComment = comment)
            } else {
                it
            }
        }
        published.value = published.value + (questionNumber to marked)
    }

    override fun observePublishedAnswerCounts(): Flow<List<PublishedAnswerCountDto>> = publishedCounts

    override suspend fun replacePublishedAnswerCounts(counts: List<PublishedAnswerCountDto>) {
        publishedCounts.value = counts
    }

    private val AnswerDto.key: AnswerKey get() = AnswerKey(ownerId, questionNumber)
}
