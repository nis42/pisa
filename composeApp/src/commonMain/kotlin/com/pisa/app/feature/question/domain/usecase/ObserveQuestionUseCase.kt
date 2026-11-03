package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import kotlinx.coroutines.flow.Flow

/** Retrieves the question with the given number, or `null` if it doesn't exist. */
class ObserveQuestionUseCase(
    private val repository: QuestionRepository,
) {
    operator fun invoke(number: Int): Flow<Question?> = repository.observeQuestion(number)
}
