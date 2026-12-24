package com.pisa.app.feature.moderation.domain.usecase

import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.moderation.domain.repository.ModerationRepository

/** Publishes the shown version of an answer and resolves its reports. */
class PublishAnswerUseCase(private val repository: ModerationRepository) {
    suspend operator fun invoke(item: ModerationItem): Result<Unit> = repository.publish(item)
}
