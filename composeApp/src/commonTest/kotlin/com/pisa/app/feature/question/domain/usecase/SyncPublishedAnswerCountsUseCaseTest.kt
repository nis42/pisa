package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncPublishedAnswerCountsUseCaseTest {

    @Test
    fun `pulls the counts and returns the result of the repository`() = runTest {
        // Given
        val repository = FakeAnswerRepository()
        repository.syncPublishedCountsResult = Result.failure(IllegalStateException("offline"))

        // When
        val result = SyncPublishedAnswerCountsUseCase(repository)()

        // Then
        assertEquals(1, repository.syncPublishedCountsCalls)
        assertTrue(result.isFailure)
    }
}
