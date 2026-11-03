package com.pisa.app.feature.question.fake

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeQuestionRepository(
    initial: List<Question> = emptyList(),
    var syncResult: Result<Unit> = Result.success(Unit),
) : QuestionRepository {
    val questions = MutableStateFlow(initial)
    var syncCalls: Int = 0
        private set

    /** When set, [sync] suspends until it completes, so tests can observe the in-flight state. */
    var syncGate: CompletableDeferred<Unit>? = null

    override fun observeQuestions(): Flow<List<Question>> = questions

    override fun observeQuestion(number: Int): Flow<Question?> =
        questions.map { all -> all.firstOrNull { it.number == number } }

    // The static list is complete: without end-of-pagination load states, `asSnapshot()` keeps
    // waiting for further pages and never returns.
    override fun observePagedQuestions(): Flow<PagingData<Question>> =
        questions.map { PagingData.from(it, sourceLoadStates = FULLY_LOADED) }

    override suspend fun sync(): Result<Unit> {
        syncCalls++
        syncGate?.await()
        return syncResult
    }

    private companion object {
        val FULLY_LOADED = LoadStates(
            refresh = LoadState.NotLoading(endOfPaginationReached = true),
            prepend = LoadState.NotLoading(endOfPaginationReached = true),
            append = LoadState.NotLoading(endOfPaginationReached = true),
        )
    }
}
