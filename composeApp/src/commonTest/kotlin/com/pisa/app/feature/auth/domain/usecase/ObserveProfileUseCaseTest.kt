package com.pisa.app.feature.auth.domain.usecase

import app.cash.turbine.test
import com.pisa.app.feature.auth.domain.entity.Profile
import com.pisa.app.feature.auth.fake.FakeProfileRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveProfileUseCaseTest {

    @Test
    fun `emits the profile from the repository`() = runTest {
        // Given
        val repository = FakeProfileRepository()
        val profile = Profile("Pilzfreund", publishAnswersByDefault = true, isSynced = true)

        ObserveProfileUseCase(repository)().test {
            assertNull(awaitItem())

            // When
            repository.profile.value = profile

            // Then
            assertEquals(profile, awaitItem())
        }
    }
}
