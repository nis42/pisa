package com.pisa.app.feature.question.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.question.domain.entity.PublishedAnswer
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ObservePublishedAnswersUseCaseTest {

    @Test
    fun `emits the published answers of the question from the repository`() = runTest {
        // Given
        val answer = PublishedAnswer(3, "user-2", "Pilzfreund", "Antwort", Instant.fromEpochMilliseconds(1))
        val repository = FakeAnswerRepository()
        repository.publishedAnswers.value = mapOf(3 to listOf(answer), 4 to emptyList())

        // When / Then
        ObservePublishedAnswersUseCase(repository)(3).test {
            assertEquals(listOf(answer), awaitItem())
        }
    }
}
