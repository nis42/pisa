package com.pisa.app.feature.greeting.domain.usecase

import com.pisa.app.feature.greeting.domain.repository.GreetingRepository

class UpdateGreetingUseCase(
    private val repository: GreetingRepository,
) {
    /** Blank messages are rejected without touching storage. */
    suspend operator fun invoke(message: String): Result<Unit> {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Greeting must not be blank"))
        return repository.updateGreeting(trimmed)
    }
}
