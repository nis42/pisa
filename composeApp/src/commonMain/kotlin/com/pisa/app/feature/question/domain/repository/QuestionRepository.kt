package com.pisa.app.feature.question.domain.repository

import androidx.paging.PagingData
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.entity.QuestionSearchQuery
import kotlinx.coroutines.flow.Flow

/** Domain contract; implemented in the data layer. Domain code never sees DTOs. */
interface QuestionRepository {
    /** Emits all locally stored questions, ordered by number. */
    fun observeQuestions(): Flow<List<Question>>

    /** Emits the question with [number], or `null` if there is no such question. */
    fun observeQuestion(number: Int): Flow<Question?>

    /** Emits locally stored questions matching [query] ordered by number, loaded page by page. */
    fun observePagedQuestions(query: QuestionSearchQuery = QuestionSearchQuery()): Flow<PagingData<Question>>

    /** Brings the local questions up to date with the shipped catalog; a no-op if they already are. */
    suspend fun sync(): Result<Unit>
}
