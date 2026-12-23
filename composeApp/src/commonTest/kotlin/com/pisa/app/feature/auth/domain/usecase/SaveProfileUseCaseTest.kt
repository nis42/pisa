package com.pisa.app.feature.auth.domain.usecase

import com.pisa.app.feature.auth.domain.entity.DisplayName
import com.pisa.app.feature.auth.domain.entity.InvalidDisplayNameException
import com.pisa.app.feature.auth.fake.FakeProfileRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SaveProfileUseCaseTest {

    private val repository = FakeProfileRepository()
    private val saveProfile = SaveProfileUseCase(repository)

    @Test
    fun `saves the trimmed display name and the publishing default`() = runTest {
        // When
        val result = saveProfile(displayName = "  Pilzfreund  ", publishAnswersByDefault = true)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf<Pair<String?, Boolean>>("Pilzfreund" to true), repository.saved)
    }

    @Test
    fun `a blank display name removes it`() = runTest {
        // When
        saveProfile(displayName = "   ", publishAnswersByDefault = false)

        // Then
        assertEquals(listOf<Pair<String?, Boolean>>(null to false), repository.saved)
    }

    @Test
    fun `rejects a display name that is too short without saving`() = runTest {
        // When
        val result = saveProfile(displayName = "A", publishAnswersByDefault = false)

        // Then
        assertIs<InvalidDisplayNameException>(result.exceptionOrNull())
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `rejects a display name that is too long without saving`() = runTest {
        // When
        val result = saveProfile(displayName = "x".repeat(DisplayName.MAX_LENGTH + 1), publishAnswersByDefault = false)

        // Then
        assertIs<InvalidDisplayNameException>(result.exceptionOrNull())
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `accepts names at the length limits`() = runTest {
        saveProfile(displayName = "x".repeat(DisplayName.MIN_LENGTH), publishAnswersByDefault = false)
        saveProfile(displayName = "x".repeat(DisplayName.MAX_LENGTH), publishAnswersByDefault = false)

        assertEquals(2, repository.saved.size)
    }

    @Test
    fun `returns the failure of the repository`() = runTest {
        // Given
        repository.saveResult = Result.failure(IllegalStateException("signed out"))

        // When / Then
        assertTrue(saveProfile(displayName = "Pilzfreund", publishAnswersByDefault = false).isFailure)
    }
}
