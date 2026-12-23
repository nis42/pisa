package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncAnswersUseCaseTest {

    @Test
    fun `delegates to the repository and returns its result`() = runTest {
        // Given
        val repository = FakeAnswerRepository().apply { syncResult = Result.failure(IllegalStateException("offline")) }

        // When
        val result = SyncAnswersUseCase(repository)()

        // Then
        assertEquals(1, repository.syncCalls)
        assertTrue(result.isFailure)
    }
}
