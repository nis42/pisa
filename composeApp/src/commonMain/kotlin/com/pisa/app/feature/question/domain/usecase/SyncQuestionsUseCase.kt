package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.repository.QuestionRepository

/** Brings the locally stored questions up to date; call on initial load. */
class SyncQuestionsUseCase(
    private val repository: QuestionRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.sync()
}
