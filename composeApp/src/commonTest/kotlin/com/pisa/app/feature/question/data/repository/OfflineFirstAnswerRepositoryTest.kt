package com.pisa.app.feature.question.data.repository

import app.cash.turbine.test
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.fake.FakeAnswerLocalDataSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class OfflineFirstAnswerRepositoryTest {

    private val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val clock = object : Clock {
        override fun now(): Instant = this@OfflineFirstAnswerRepositoryTest.now
    }
    private val local = FakeAnswerLocalDataSource()
    private val repository = OfflineFirstAnswerRepository(local, clock)

    @Test
    fun `observeAnswer is null when no answer was noted`() = runTest {
        repository.observeAnswer(1).test {
            assertNull(awaitItem())
        }
    }

    @Test
    fun `observeAnswer maps the local row to a domain answer`() = runTest {
        // Given
        local.answers.value = mapOf(
            1 to AnswerDto(questionNumber = 1, text = "Antwort", updatedAtMillis = 42, syncStatus = SyncStatus.SYNCED),
        )

        // When / Then
        repository.observeAnswer(1).test {
            assertEquals(
                Answer(questionNumber = 1, text = "Antwort", updatedAt = Instant.fromEpochMilliseconds(42), isSynced = true),
                awaitItem(),
            )
        }
    }

    @Test
    fun `observeAnswers maps the local rows of the given questions`() = runTest {
        // Given
        local.answers.value = mapOf(
            1 to AnswerDto(questionNumber = 1, text = "Eins", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED),
            2 to AnswerDto(questionNumber = 2, text = "Zwei", updatedAtMillis = 2, syncStatus = SyncStatus.PENDING),
        )

        // When / Then
        repository.observeAnswers(listOf(2, 3)).test {
            assertEquals(
                listOf(Answer(questionNumber = 2, text = "Zwei", updatedAt = Instant.fromEpochMilliseconds(2), isSynced = false)),
                awaitItem(),
            )
        }
    }

    @Test
    fun `saveAnswer stores the answer locally as pending with the current time`() = runTest {
        // When
        val result = repository.saveAnswer(questionNumber = 1, text = "Amanita muscaria")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            AnswerDto(
                questionNumber = 1,
                text = "Amanita muscaria",
                updatedAtMillis = now.toEpochMilliseconds(),
                syncStatus = SyncStatus.PENDING,
            ),
            local.answers.value[1],
        )
    }

    @Test
    fun `saveAnswer overwrites a synced answer and marks it pending again`() = runTest {
        // Given
        local.answers.value = mapOf(
            1 to AnswerDto(questionNumber = 1, text = "Alt", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED),
        )

        // When
        repository.saveAnswer(questionNumber = 1, text = "Neu")

        // Then
        val stored = local.answers.value.getValue(1)
        assertEquals("Neu", stored.text)
        assertEquals(SyncStatus.PENDING, stored.syncStatus)
    }

    @Test
    fun `saveAnswer fails when the local write fails`() = runTest {
        // Given
        local.upsertError = IllegalStateException("disk full")

        // When
        val result = repository.saveAnswer(questionNumber = 1, text = "Antwort")

        // Then
        assertTrue(result.isFailure)
        assertNull(local.answers.value[1])
    }
}
