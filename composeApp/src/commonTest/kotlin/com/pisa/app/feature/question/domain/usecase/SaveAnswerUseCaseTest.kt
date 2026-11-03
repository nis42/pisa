package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SaveAnswerUseCaseTest {

    @Test
    fun `delegates to the repository and returns its result`() = runTest {
        // Given
        val repository = FakeAnswerRepository(saveResult = Result.failure(IllegalStateException("disk full")))

        // When
        val result = SaveAnswerUseCase(repository)(questionNumber = 3, text = "Antwort")

        // Then
        assertEquals(listOf(3 to "Antwort"), repository.saved)
        assertTrue(result.isFailure)
    }
}
