package com.pisa.app.feature.question.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.fake.FakeQuestionRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetQuestionsUseCaseTest {

    @Test
    fun `emits all questions from the repository`() = runTest {
        // Given
        val questions = listOf(
            Question(number = 1, text = "Erste Frage", points = 3),
            Question(number = 2, text = "Zweite Frage", points = 5),
        )
        val repository = FakeQuestionRepository(initial = questions)

        // When / Then
        GetQuestionsUseCase(repository)().test {
            assertEquals(questions, awaitItem())
        }
    }
}
