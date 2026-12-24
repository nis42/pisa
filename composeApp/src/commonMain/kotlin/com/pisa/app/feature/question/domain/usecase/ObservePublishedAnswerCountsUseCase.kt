package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.repository.AnswerRepository
import kotlinx.coroutines.flow.Flow

/** How many published answers each question has, by question number (missing = none), as last pulled. */
class ObservePublishedAnswerCountsUseCase(private val repository: AnswerRepository) {
    operator fun invoke(): Flow<Map<Int, Int>> = repository.observePublishedAnswerCounts()
}
