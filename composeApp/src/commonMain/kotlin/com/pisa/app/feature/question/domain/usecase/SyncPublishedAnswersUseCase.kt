package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.repository.AnswerRepository

/** Pulls other users' published answers to a question; on failure the cached ones stay. */
class SyncPublishedAnswersUseCase(private val repository: AnswerRepository) {
    suspend operator fun invoke(questionNumber: Int): Result<Unit> = repository.syncPublishedAnswers(questionNumber)
}
