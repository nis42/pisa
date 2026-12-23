package com.pisa.app.feature.question.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class SyncAnswersWhenSignedInUseCaseTest {

    @Test
    fun `passes on the results of the repository`() = runTest {
        // Given
        val repository = FakeAnswerRepository()

        SyncAnswersWhenSignedInUseCase(repository)().test {
            // When
            repository.signedInSyncResults.emit(Result.success(Unit))
            repository.signedInSyncResults.emit(Result.failure(IllegalStateException("offline")))

            // Then
            assertTrue(awaitItem().isSuccess)
            assertTrue(awaitItem().isFailure)
        }
    }
}
