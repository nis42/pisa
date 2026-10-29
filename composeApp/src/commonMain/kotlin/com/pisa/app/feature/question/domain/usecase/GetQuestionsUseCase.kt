package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import kotlinx.coroutines.flow.Flow

/** Retrieves all questions, ordered by number; re-emits whenever they change. */
class GetQuestionsUseCase(
    private val repository: QuestionRepository,
) {
    operator fun invoke(): Flow<List<Question>> = repository.observeQuestions()
}
