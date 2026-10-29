package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.fake.FakeQuestionRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncQuestionsUseCaseTest {

    @Test
    fun `delegates to the repository and returns its result`() = runTest {
        // Given
        val repository = FakeQuestionRepository(syncResult = Result.failure(IllegalStateException("corrupt")))

        // When
        val result = SyncQuestionsUseCase(repository)()

        // Then
        assertEquals(1, repository.syncCalls)
        assertTrue(result.isFailure)
    }
}
