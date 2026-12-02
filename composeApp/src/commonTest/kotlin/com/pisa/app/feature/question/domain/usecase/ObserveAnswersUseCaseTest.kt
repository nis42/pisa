package com.pisa.app.feature.question.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ObserveAnswersUseCaseTest {

    private fun answer(number: Int) =
        Answer(questionNumber = number, text = "Antwort $number", updatedAt = Instant.fromEpochMilliseconds(0), isSynced = true)

    @Test
    fun `emits the answers to the given questions by number`() = runTest {
        // Given
        val repository = FakeAnswerRepository(initial = listOf(answer(1), answer(2), answer(3)))

        // When / Then
        ObserveAnswersUseCase(repository)(listOf(1, 3, 4)).test {
            assertEquals(mapOf(1 to answer(1), 3 to answer(3)), awaitItem())
        }
    }
}
