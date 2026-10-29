package com.pisa.app.feature.greeting.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.greeting.domain.model.Greeting
import com.pisa.app.feature.greeting.fake.FakeGreetingRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GreetingUseCasesTest {

    private val repository = FakeGreetingRepository(initial = Greeting(message = "Hallo", isSynced = true))

    @Test
    fun `ObserveGreetingUseCase emits the repository greeting`() = runTest {
        ObserveGreetingUseCase(repository)().test {
            assertEquals(Greeting(message = "Hallo", isSynced = true), awaitItem())
        }
    }

    @Test
    fun `SyncGreetingUseCase delegates to the repository and returns its result`() = runTest {
        // Given
        repository.syncResult = Result.failure(IllegalStateException("offline"))

        // When
        val result = SyncGreetingUseCase(repository)()

        // Then
        assertEquals(1, repository.syncCalls)
        assertTrue(result.isFailure)
    }

    @Test
    fun `UpdateGreetingUseCase trims the message before saving`() = runTest {
        // When
        val result = UpdateGreetingUseCase(repository)("  Servus  ")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf("Servus"), repository.updates)
    }

    @Test
    fun `UpdateGreetingUseCase rejects blank messages without touching the repository`() = runTest {
        // When
        val result = UpdateGreetingUseCase(repository)("   ")

        // Then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
        assertTrue(repository.updates.isEmpty())
    }
}
