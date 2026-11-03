package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.repository.AnswerRepository

/** Notes the user's answer to a question. */
class SaveAnswerUseCase(
    private val repository: AnswerRepository,
) {
    suspend operator fun invoke(questionNumber: Int, text: String): Result<Unit> =
        repository.saveAnswer(questionNumber, text)
}
