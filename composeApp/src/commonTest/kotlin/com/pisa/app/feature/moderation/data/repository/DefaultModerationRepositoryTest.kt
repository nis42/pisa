package com.pisa.app.feature.moderation.data.repository

import com.pisa.app.feature.moderation.data.remote.DismissReportsRemoteDto
import com.pisa.app.feature.moderation.data.remote.ModerationItemRemoteDto
import com.pisa.app.feature.moderation.data.remote.ReviewAnswerRemoteDto
import com.pisa.app.feature.moderation.domain.entity.AnswerChangedException
import com.pisa.app.feature.moderation.domain.entity.NotAModeratorException
import com.pisa.app.feature.moderation.fake.FakeModerationRemoteDataSource
import com.pisa.app.feature.moderation.fake.moderationItem
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DefaultModerationRepositoryTest {

    private val remote = FakeModerationRemoteDataSource()
    private val repository = DefaultModerationRepository(remote)
    private val item = moderationItem(authorId = "user-2", questionNumber = 3, version = "v-1")

    @Test
    fun `getQueue maps the rows in the backends order`() = runTest {
        // Given
        remote.queue += ModerationItemRemoteDto("user-3", null, 5, "Gemeldet", "published", reportCount = 1, updatedAt = "a")
        remote.queue += ModerationItemRemoteDto("user-2", "Pilzfreund", 3, "Neu", "in_review", updatedAt = "b")

        // When
        val queue = repository.getQueue().getOrThrow()

        // Then
        assertEquals(listOf(5, 3), queue.map { it.questionNumber })
        assertEquals(listOf(AnswerStatus.PUBLISHED, AnswerStatus.IN_REVIEW), queue.map { it.status })
        assertEquals(listOf("a", "b"), queue.map { it.version })
    }

    @Test
    fun `getQueue fails without the moderator role`() = runTest {
        remote.error = NotAModeratorException()

        assertIs<NotAModeratorException>(repository.getQueue().exceptionOrNull())
    }

    @Test
    fun `publish reviews the shown version`() = runTest {
        // When
        val result = repository.publish(item)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(ReviewAnswerRemoteDto("user-2", 3, "v-1", decision = "publish", reason = null)), remote.reviews)
    }

    @Test
    fun `reject reviews the shown version with the reason`() = runTest {
        // When
        val result = repository.reject(item, "Fachlich falsch")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            listOf(ReviewAnswerRemoteDto("user-2", 3, "v-1", decision = "reject", reason = "Fachlich falsch")),
            remote.reviews,
        )
    }

    @Test
    fun `a decision on a changed answer fails`() = runTest {
        remote.error = AnswerChangedException()

        assertIs<AnswerChangedException>(repository.publish(item).exceptionOrNull())
        assertIs<AnswerChangedException>(repository.reject(item, "Grund").exceptionOrNull())
    }

    @Test
    fun `dismissReports dismisses the reports of the answer`() = runTest {
        // When
        val result = repository.dismissReports(item)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(DismissReportsRemoteDto("user-2", 3)), remote.dismissals)
    }

    @Test
    fun `dismissReports fails when the backend is unreachable`() = runTest {
        remote.error = IllegalStateException("offline")

        assertTrue(repository.dismissReports(item).isFailure)
    }
}
