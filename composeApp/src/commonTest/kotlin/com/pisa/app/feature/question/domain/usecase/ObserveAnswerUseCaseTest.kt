package com.pisa.app.feature.question.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ObserveAnswerUseCaseTest {

    @Test
    fun `emits the answer to the given question`() = runTest {
        // Given
        val answer = Answer(questionNumber = 1, text = "Antwort", updatedAt = Instant.fromEpochMilliseconds(0), isSynced = true)
        val repository = FakeAnswerRepository(initial = listOf(answer))

        // When / Then
        ObserveAnswerUseCase(repository)(1).test {
            assertEquals(answer, awaitItem())
        }
    }
}
