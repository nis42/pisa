package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.repository.AnswerRepository

/** Syncs the user's answers with the backend; call on initial load. */
class SyncAnswersUseCase(
    private val repository: AnswerRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.sync()
}
