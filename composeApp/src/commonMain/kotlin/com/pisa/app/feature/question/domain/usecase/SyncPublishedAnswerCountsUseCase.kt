package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.repository.AnswerRepository

/** Pulls the published answer counts of all questions; on failure the cached ones stay. */
class SyncPublishedAnswerCountsUseCase(private val repository: AnswerRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.syncPublishedAnswerCounts()
}
