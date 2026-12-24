package com.pisa.app.feature.moderation.di

import com.pisa.app.feature.moderation.domain.repository.ModerationRepository
import com.pisa.app.feature.moderation.domain.usecase.DismissReportsUseCase
import com.pisa.app.feature.moderation.domain.usecase.GetModerationQueueUseCase
import com.pisa.app.feature.moderation.domain.usecase.PublishAnswerUseCase
import com.pisa.app.feature.moderation.domain.usecase.RejectAnswerUseCase
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Module

/** All bindings of the moderation feature; data and presentation classes are picked up by the scan. */
@Module
@ComponentScan("com.pisa.app.feature.moderation")
class ModerationModule {
    @Factory
    fun getModerationQueueUseCase(repository: ModerationRepository): GetModerationQueueUseCase =
        GetModerationQueueUseCase(repository)

    @Factory
    fun publishAnswerUseCase(repository: ModerationRepository): PublishAnswerUseCase = PublishAnswerUseCase(repository)

    @Factory
    fun rejectAnswerUseCase(repository: ModerationRepository): RejectAnswerUseCase = RejectAnswerUseCase(repository)

    @Factory
    fun dismissReportsUseCase(repository: ModerationRepository): DismissReportsUseCase = DismissReportsUseCase(repository)
}
