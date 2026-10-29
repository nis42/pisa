package com.pisa.app.feature.greeting.domain.usecase

import com.pisa.app.feature.greeting.domain.repository.GreetingRepository

class SyncGreetingUseCase(
    private val repository: GreetingRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.sync()
}
