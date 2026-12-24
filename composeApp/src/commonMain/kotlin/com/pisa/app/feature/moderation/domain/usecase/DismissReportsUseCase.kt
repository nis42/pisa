package com.pisa.app.feature.moderation.domain.usecase

import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.moderation.domain.repository.ModerationRepository

/** Removes the reports of an answer as unfounded and brings it back online. */
class DismissReportsUseCase(private val repository: ModerationRepository) {
    suspend operator fun invoke(item: ModerationItem): Result<Unit> = repository.dismissReports(item)
}
