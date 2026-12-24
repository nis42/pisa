package com.pisa.app.feature.question.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ObservePublishedAnswerCountsUseCaseTest {

    @Test
    fun `emits the published answer counts from the repository`() = runTest {
        // Given
        val repository = FakeAnswerRepository()

        ObservePublishedAnswerCountsUseCase(repository)().test {
            assertEquals(emptyMap(), awaitItem())

            // When
            repository.publishedAnswerCounts.value = mapOf(3 to 2)

            // Then
            assertEquals(mapOf(3 to 2), awaitItem())
        }
    }
}
