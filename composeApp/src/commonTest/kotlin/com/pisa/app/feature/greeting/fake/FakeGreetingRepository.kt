package com.pisa.app.feature.greeting.fake

import com.pisa.app.feature.greeting.domain.model.Greeting
import com.pisa.app.feature.greeting.domain.repository.GreetingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGreetingRepository(
    initial: Greeting? = null,
    var syncResult: Result<Unit> = Result.success(Unit),
    /** Greeting that a successful sync "pulls" into local storage. */
    var remoteGreeting: Greeting? = null,
) : GreetingRepository {
    val greeting = MutableStateFlow(initial)
    var syncCalls: Int = 0
        private set
    val updates: MutableList<String> = mutableListOf()

    override fun observeGreeting(): Flow<Greeting?> = greeting

    override suspend fun updateGreeting(message: String): Result<Unit> {
        updates += message
        greeting.value = Greeting(message = message, isSynced = false)
        return sync()
    }

    override suspend fun sync(): Result<Unit> {
        syncCalls++
        if (syncResult.isSuccess) {
            greeting.value = remoteGreeting ?: greeting.value?.copy(isSynced = true)
        }
        return syncResult
    }
}
