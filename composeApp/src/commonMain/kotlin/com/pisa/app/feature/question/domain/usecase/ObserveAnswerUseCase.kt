package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.flow.Flow

/** Retrieves the user's answer to a question, or `null` if none was noted yet. */
class ObserveAnswerUseCase(
    private val repository: AnswerRepository,
) {
    operator fun invoke(questionNumber: Int): Flow<Answer?> = repository.observeAnswer(questionNumber)
}
