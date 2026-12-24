package com.pisa.app.feature.moderation.domain.usecase

import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.moderation.domain.repository.ModerationRepository

/** Answers waiting for review and reported answers, reported ones first. */
class GetModerationQueueUseCase(private val repository: ModerationRepository) {
    suspend operator fun invoke(): Result<List<ModerationItem>> = repository.getQueue()
}
