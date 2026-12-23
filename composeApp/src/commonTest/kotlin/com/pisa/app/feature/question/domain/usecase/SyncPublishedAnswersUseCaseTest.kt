package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncPublishedAnswersUseCaseTest {

    @Test
    fun `pulls the published answers of the question and returns the result`() = runTest {
        // Given
        val repository = FakeAnswerRepository()
        repository.syncPublishedResult = Result.failure(IllegalStateException("offline"))

        // When
        val result = SyncPublishedAnswersUseCase(repository)(3)

        // Then
        assertEquals(listOf(3), repository.syncedPublished)
        assertTrue(result.isFailure)
    }
}
