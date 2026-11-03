package com.pisa.app.feature.question.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.fake.FakeQuestionRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveQuestionUseCaseTest {

    private val question = Question(number = 2, text = "Zweite Frage", points = 5)
    private val repository = FakeQuestionRepository(initial = listOf(question))

    @Test
    fun `emits the question with the given number`() = runTest {
        ObserveQuestionUseCase(repository)(2).test {
            assertEquals(question, awaitItem())
        }
    }

    @Test
    fun `emits null for an unknown number`() = runTest {
        ObserveQuestionUseCase(repository)(99).test {
            assertNull(awaitItem())
        }
    }
}
