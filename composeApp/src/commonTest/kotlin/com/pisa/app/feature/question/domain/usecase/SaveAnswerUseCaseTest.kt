package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.auth.domain.entity.Profile
import com.pisa.app.feature.auth.fake.FakeProfileRepository
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class SaveAnswerUseCaseTest {

    private val named = Profile("Pilzfreund", publishAnswersByDefault = false, isSynced = true)
    private val namedWithDefault = named.copy(publishAnswersByDefault = true)

    private fun existing(status: AnswerStatus) =
        Answer(3, "Alt", Instant.fromEpochMilliseconds(0), isSynced = true, status = status)

    /** Saves with [publish] and returns the `publish` the repository got (`null` if it wasn't called). */
    private suspend fun publishPassedOn(
        profile: Profile?,
        publish: Boolean?,
        current: Answer? = null,
    ): Boolean? {
        val repository = FakeAnswerRepository(initial = listOfNotNull(current))
        SaveAnswerUseCase(repository, FakeProfileRepository(profile))(questionNumber = 3, text = "Antwort", publish = publish)
        return repository.savedPublish.singleOrNull()
    }

    @Test
    fun `delegates to the repository and returns its result`() = runTest {
        // Given
        val repository = FakeAnswerRepository(saveResult = Result.failure(IllegalStateException("disk full")))

        // When
        val result = SaveAnswerUseCase(repository, FakeProfileRepository())(questionNumber = 3, text = "Antwort")

        // Then
        assertEquals(listOf(3 to "Antwort"), repository.saved)
        assertTrue(result.isFailure)
    }

    @Test
    fun `an explicit choice is passed on`() = runTest {
        assertEquals(true, publishPassedOn(named, publish = true))
        assertEquals(false, publishPassedOn(named, publish = false, current = existing(AnswerStatus.PUBLISHED)))
    }

    @Test
    fun `a new answer follows the default if the user can publish`() = runTest {
        assertEquals(true, publishPassedOn(namedWithDefault, publish = null))
    }

    @Test
    fun `a new answer stays private when the default is off`() = runTest {
        assertEquals(false, publishPassedOn(named, publish = null))
    }

    @Test
    fun `a new answer stays private without a display name even with the default on`() = runTest {
        val noName = Profile(displayName = null, publishAnswersByDefault = true, isSynced = true)

        assertEquals(false, publishPassedOn(noName, publish = null))
    }

    @Test
    fun `a new answer stays private while signed out`() = runTest {
        assertEquals(false, publishPassedOn(profile = null, publish = null))
    }

    @Test
    fun `without a choice an existing answer keeps being submitted`() = runTest {
        listOf(AnswerStatus.IN_REVIEW, AnswerStatus.REJECTED, AnswerStatus.PUBLISHED).forEach { status ->
            assertEquals(true, publishPassedOn(named, publish = null, current = existing(status)))
        }
    }

    @Test
    fun `without a choice an existing private answer stays private despite the default`() = runTest {
        assertEquals(false, publishPassedOn(namedWithDefault, publish = null, current = existing(AnswerStatus.PRIVATE)))
    }

    @Test
    fun `publishing without a display name fails without saving`() = runTest {
        // Given
        val repository = FakeAnswerRepository()

        // When
        val result = SaveAnswerUseCase(repository, FakeProfileRepository(Profile.Empty))(3, "Antwort", publish = true)

        // Then
        assertIs<DisplayNameRequiredException>(result.exceptionOrNull())
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `keeping a submitted answer fails without a display name`() = runTest {
        // Given: the name was removed after the answer was submitted
        val repository = FakeAnswerRepository(initial = listOf(existing(AnswerStatus.PUBLISHED)))

        // When
        val result = SaveAnswerUseCase(repository, FakeProfileRepository(Profile.Empty))(3, "Antwort")

        // Then
        assertIs<DisplayNameRequiredException>(result.exceptionOrNull())
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `making an answer private works without a display name`() = runTest {
        assertEquals(false, publishPassedOn(profile = null, publish = false, current = existing(AnswerStatus.PUBLISHED)))
    }
}
