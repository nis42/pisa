package com.pisa.app.feature.auth.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.auth.fake.FakeProfileRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class SyncProfileWhenSignedInUseCaseTest {

    @Test
    fun `passes on the results of the repository`() = runTest {
        // Given
        val repository = FakeProfileRepository()

        SyncProfileWhenSignedInUseCase(repository)().test {
            // When
            repository.signedInSyncResults.emit(Result.success(Unit))
            repository.signedInSyncResults.emit(Result.failure(IllegalStateException("offline")))

            // Then
            assertTrue(awaitItem().isSuccess)
            assertTrue(awaitItem().isFailure)
        }
    }
}
