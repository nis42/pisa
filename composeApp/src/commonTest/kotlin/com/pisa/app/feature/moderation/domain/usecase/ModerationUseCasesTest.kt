package com.pisa.app.feature.moderation.domain.usecase

import com.pisa.app.feature.moderation.domain.entity.RejectionReasonRequiredException
import com.pisa.app.feature.moderation.fake.FakeModerationRepository
import com.pisa.app.feature.moderation.fake.moderationItem
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ModerationUseCasesTest {

    private val repository = FakeModerationRepository()
    private val item = moderationItem()

    @Test
    fun `GetModerationQueueUseCase returns the queue of the repository`() = runTest {
        // Given
        repository.queue = Result.success(listOf(item))

        // When
        val result = GetModerationQueueUseCase(repository)()

        // Then
        assertEquals(listOf(item), result.getOrThrow())
        assertEquals(1, repository.getQueueCalls)
    }

    @Test
    fun `GetModerationQueueUseCase passes on a failure`() = runTest {
        repository.queue = Result.failure(IllegalStateException("offline"))

        assertTrue(GetModerationQueueUseCase(repository)().isFailure)
    }

    @Test
    fun `PublishAnswerUseCase publishes the item and returns the result`() = runTest {
        // Given
        repository.publishResult = Result.failure(IllegalStateException("offline"))

        // When
        val result = PublishAnswerUseCase(repository)(item)

        // Then
        assertEquals(listOf(item), repository.published)
        assertTrue(result.isFailure)
    }

    @Test
    fun `RejectAnswerUseCase rejects with the trimmed reason`() = runTest {
        // When
        val result = RejectAnswerUseCase(repository)(item, "  Fachlich falsch \n")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(item to "Fachlich falsch"), repository.rejected)
    }

    @Test
    fun `RejectAnswerUseCase needs a reason and does not call the repository without one`() = runTest {
        // When
        val result = RejectAnswerUseCase(repository)(item, "   ")

        // Then
        assertIs<RejectionReasonRequiredException>(result.exceptionOrNull())
        assertTrue(repository.rejected.isEmpty())
    }

    @Test
    fun `RejectAnswerUseCase passes on the failure of the repository`() = runTest {
        repository.rejectResult = Result.failure(IllegalStateException("offline"))

        assertTrue(RejectAnswerUseCase(repository)(item, "Grund").isFailure)
    }

    @Test
    fun `DismissReportsUseCase dismisses the reports of the item and returns the result`() = runTest {
        // Given
        repository.dismissResult = Result.failure(IllegalStateException("offline"))

        // When
        val result = DismissReportsUseCase(repository)(item)

        // Then
        assertEquals(listOf(item), repository.dismissed)
        assertTrue(result.isFailure)
    }
}
