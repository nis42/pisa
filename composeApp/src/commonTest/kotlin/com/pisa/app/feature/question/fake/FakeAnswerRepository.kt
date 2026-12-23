package com.pisa.app.feature.question.fake

import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

class FakeAnswerRepository(
    initial: List<Answer> = emptyList(),
    var saveResult: Result<Unit> = Result.success(Unit),
) : AnswerRepository {
    val answers = MutableStateFlow(initial.associateBy { it.questionNumber })
    val saved = mutableListOf<Pair<Int, String>>()

    /** When set, [saveAnswer] suspends until it completes, so tests can observe the in-flight state. */
    var saveGate: CompletableDeferred<Unit>? = null

    /** When set, [observeAnswer] fails with it, like a database that can't be read. */
    var observeError: Throwable? = null

    override fun observeAnswer(questionNumber: Int): Flow<Answer?> = answers.map {
        observeError?.let { error -> throw error }
        it[questionNumber]
    }

    /** How often [observeAnswers] was called, so tests can check answers are loaded in one go. */
    var observeAnswersCalls = 0

    override fun observeAnswers(questionNumbers: List<Int>): Flow<List<Answer>> {
        observeAnswersCalls++
        return answers.map { all ->
            observeError?.let { error -> throw error }
            questionNumbers.mapNotNull { all[it] }
        }
    }

    var syncResult: Result<Unit> = Result.success(Unit)
    var syncCalls: Int = 0
        private set

    override suspend fun sync(): Result<Unit> {
        syncCalls++
        return syncResult
    }

    /** Tests emit the results of "sync when signed in" here. */
    val signedInSyncResults = MutableSharedFlow<Result<Unit>>()

    override fun syncWhenSignedIn(): Flow<Result<Unit>> = signedInSyncResults

    /** Like the real repository: a successful save is stored locally as not yet synced. */
    override suspend fun saveAnswer(questionNumber: Int, text: String): Result<Unit> {
        saved += questionNumber to text
        saveGate?.await()
        if (saveResult.isSuccess) {
            val answer = Answer(questionNumber, text, updatedAt = Instant.fromEpochMilliseconds(0), isSynced = false)
            answers.value = answers.value + (questionNumber to answer)
        }
        return saveResult
    }
}
