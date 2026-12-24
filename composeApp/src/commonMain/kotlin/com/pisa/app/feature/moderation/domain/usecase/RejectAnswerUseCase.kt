package com.pisa.app.feature.moderation.domain.usecase

import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.moderation.domain.entity.RejectionReasonRequiredException
import com.pisa.app.feature.moderation.domain.repository.ModerationRepository

/**
 * Rejects the shown version of an answer and resolves its reports. The reason is shown to the author, so it is
 * required (fails with [RejectionReasonRequiredException] when blank) and trimmed.
 */
class RejectAnswerUseCase(private val repository: ModerationRepository) {
    suspend operator fun invoke(item: ModerationItem, reason: String): Result<Unit> {
        val trimmed = reason.trim()
        if (trimmed.isEmpty()) return Result.failure(RejectionReasonRequiredException())
        return repository.reject(item, trimmed)
    }
}
