package com.pisa.app.feature.greeting.domain.usecase

import com.pisa.app.feature.greeting.domain.model.Greeting
import com.pisa.app.feature.greeting.domain.repository.GreetingRepository
import kotlinx.coroutines.flow.Flow

class ObserveGreetingUseCase(
    private val repository: GreetingRepository,
) {
    operator fun invoke(): Flow<Greeting?> = repository.observeGreeting()
}
