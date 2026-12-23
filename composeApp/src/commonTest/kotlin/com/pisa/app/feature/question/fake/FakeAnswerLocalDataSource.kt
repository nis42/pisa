package com.pisa.app.feature.question.fake

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.local.AnswerLocalDataSource
import com.pisa.app.feature.question.data.local.PublishedAnswerDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Mirrors the DAOs: one row per question number, upsert replaces it, pending rows win over pulls. */
class FakeAnswerLocalDataSource(
    initial: List<AnswerDto> = emptyList(),
) : AnswerLocalDataSource {
    val answers = MutableStateFlow(initial.associateBy { it.questionNumber })

    /** Cached published answers of other users, by question number. */
    val published = MutableStateFlow<Map<Int, List<PublishedAnswerDto>>>(emptyMap())

    /** When set, [upsert] throws it, e.g. to simulate a failing database write. */
    var upsertError: Exception? = null

    /** Runs right before [markSynced] looks at the row, so tests can simulate an edit during a push. */
    var beforeMarkSynced: (() -> Unit)? = null

    override fun observeAnswer(questionNumber: Int): Flow<AnswerDto?> = answers.map { it[questionNumber] }

    override fun observeAnswers(questionNumbers: List<Int>): Flow<List<AnswerDto>> =
        answers.map { all -> questionNumbers.mapNotNull { all[it] } }

    override suspend fun get(questionNumber: Int): AnswerDto? = answers.value[questionNumber]

    override suspend fun upsert(answer: AnswerDto) {
        upsertError?.let { throw it }
        answers.value = answers.value + (answer.questionNumber to answer)
    }

    override suspend fun getPending(): List<AnswerDto> =
        answers.value.values.filter { it.syncStatus == SyncStatus.PENDING }

    // Conditional like the DAO: only if the row is still exactly the pushed version.
    override suspend fun markSynced(answer: AnswerDto) {
        beforeMarkSynced?.invoke()
        val current = answers.value[answer.questionNumber] ?: return
        if (current.text == answer.text &&
            current.updatedAtMillis == answer.updatedAtMillis &&
            current.status == answer.status &&
            current.syncStatus == SyncStatus.PENDING
        ) {
            answers.value = answers.value + (answer.questionNumber to current.copy(syncStatus = SyncStatus.SYNCED))
        }
    }

    override suspend fun upsertSyncedIfNotPending(remote: List<AnswerDto>) {
        for (answer in remote) {
            val local = answers.value[answer.questionNumber]
            val replaceable = local == null ||
                (local.syncStatus != SyncStatus.PENDING && answer.updatedAtMillis >= local.updatedAtMillis)
            if (replaceable) {
                answers.value = answers.value + (answer.questionNumber to answer.copy(syncStatus = SyncStatus.SYNCED))
            }
        }
    }

    // Newest first, like the DAO query.
    override fun observePublishedAnswers(questionNumber: Int): Flow<List<PublishedAnswerDto>> =
        published.map { all -> all[questionNumber].orEmpty().sortedByDescending { it.updatedAtMillis } }

    override suspend fun replacePublishedAnswers(questionNumber: Int, answers: List<PublishedAnswerDto>) {
        published.value = published.value + (questionNumber to answers)
    }
}
