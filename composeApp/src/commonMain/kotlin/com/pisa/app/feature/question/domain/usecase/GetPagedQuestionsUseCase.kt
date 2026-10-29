package com.pisa.app.feature.question.domain.usecase

import androidx.paging.PagingData
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import kotlinx.coroutines.flow.Flow

/** Retrieves all questions ordered by number, loaded page by page as the list is scrolled. */
class GetPagedQuestionsUseCase(
    private val repository: QuestionRepository,
) {
    operator fun invoke(): Flow<PagingData<Question>> = repository.observePagedQuestions()
}
