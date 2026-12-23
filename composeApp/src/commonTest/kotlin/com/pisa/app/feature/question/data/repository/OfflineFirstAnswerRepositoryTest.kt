package com.pisa.app.feature.question.data.repository

import app.cash.turbine.test
import com.pisa.app.core.auth.AuthSession
import com.pisa.app.core.auth.FakeSessionStore
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.remote.AnswerRemoteDto
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.fake.FakeAnswerLocalDataSource
import com.pisa.app.feature.question.fake.FakeAnswerRemoteDataSource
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
    private val remote = FakeAnswerRemoteDataSource()
    private val sessions = FakeSessionStore()
    private val repository = OfflineFirstAnswerRepository(local, remote, sessions, clock)

    private fun signIn() {
        sessions.session.value = AuthSession(accessToken = "token", refreshToken = "refresh", userId = "user-1", email = null)
    }

    private fun remoteAnswer(number: Int, text: String, updatedAtMillis: Long) = AnswerRemoteDto(
        userId = "user-1",
        questionNumber = number,
        text = text,
        updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis).toString(),
    )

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
    fun `saveAnswer while signed in pushes the answer and marks it synced`() = runTest {
        // Given
        signIn()

        // When
        val result = repository.saveAnswer(questionNumber = 1, text = "Amanita muscaria")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(SyncStatus.SYNCED, local.answers.value.getValue(1).syncStatus)
        assertEquals("Amanita muscaria", remote.rows.getValue(1).text)
        assertEquals("user-1", remote.rows.getValue(1).userId)
    }

    @Test
    fun `saveAnswer is still successful and stays pending when the backend is unreachable`() = runTest {
        // Given
        signIn()
        remote.error = IllegalStateException("offline")

        // When
        val result = repository.saveAnswer(questionNumber = 1, text = "Antwort")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(SyncStatus.PENDING, local.answers.value.getValue(1).syncStatus)
    }

    @Test
    fun `sync does nothing while signed out and keeps pending answers`() = runTest {
        // Given
        local.answers.value = mapOf(
            1 to AnswerDto(questionNumber = 1, text = "Lokal", updatedAtMillis = 1, syncStatus = SyncStatus.PENDING),
        )

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertTrue(remote.pushes.isEmpty())
        assertEquals(SyncStatus.PENDING, local.answers.value.getValue(1).syncStatus)
    }

    @Test
    fun `sync pushes pending answers before pulling`() = runTest {
        // Given: a pending local answer to a question that also has an older remote answer
        signIn()
        local.answers.value = mapOf(
            1 to AnswerDto(questionNumber = 1, text = "Lokal neu", updatedAtMillis = 2_000, syncStatus = SyncStatus.PENDING),
        )
        remote.rows[1] = remoteAnswer(number = 1, text = "Remote alt", updatedAtMillis = 1_000)

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertEquals("Lokal neu", remote.rows.getValue(1).text)
        assertEquals(
            AnswerDto(questionNumber = 1, text = "Lokal neu", updatedAtMillis = 2_000, syncStatus = SyncStatus.SYNCED),
            local.answers.value[1],
        )
    }

    @Test
    fun `sync pulls remote answers that do not exist locally as synced`() = runTest {
        // Given
        signIn()
        remote.rows[3] = remoteAnswer(number = 3, text = "Von anderem Gerät", updatedAtMillis = 5_000)

        // When
        repository.sync()

        // Then
        assertEquals(
            AnswerDto(questionNumber = 3, text = "Von anderem Gerät", updatedAtMillis = 5_000, syncStatus = SyncStatus.SYNCED),
            local.answers.value[3],
        )
    }

    @Test
    fun `sync replaces an older synced answer with a newer remote one`() = runTest {
        // Given
        signIn()
        local.answers.value = mapOf(
            1 to AnswerDto(questionNumber = 1, text = "Alt", updatedAtMillis = 1_000, syncStatus = SyncStatus.SYNCED),
        )
        remote.rows[1] = remoteAnswer(number = 1, text = "Neuer von anderem Gerät", updatedAtMillis = 2_000)

        // When
        repository.sync()

        // Then
        assertEquals("Neuer von anderem Gerät", local.answers.value.getValue(1).text)
    }

    @Test
    fun `sync never overwrites an answer that changed while it was being pushed`() = runTest {
        // Given: the user edits the answer after it was pushed but before it is marked synced
        signIn()
        val pushed = AnswerDto(questionNumber = 1, text = "Gepusht", updatedAtMillis = 1_000, syncStatus = SyncStatus.PENDING)
        local.answers.value = mapOf(1 to pushed)
        local.beforeMarkSynced = {
            local.answers.value = mapOf(1 to pushed.copy(text = "Danach bearbeitet", updatedAtMillis = 2_000))
        }

        // When
        repository.sync()

        // Then: the edit stays pending and the pull did not overwrite it
        assertEquals(
            AnswerDto(questionNumber = 1, text = "Danach bearbeitet", updatedAtMillis = 2_000, syncStatus = SyncStatus.PENDING),
            local.answers.value[1],
        )
    }

    @Test
    fun `syncWhenSignedIn pushes answers noted while signed out once a user signs in`() = runTest {
        // Given: an answer written before there was an account
        local.answers.value = mapOf(
            1 to AnswerDto(questionNumber = 1, text = "Vor dem Login", updatedAtMillis = 1_000, syncStatus = SyncStatus.PENDING),
        )

        repository.syncWhenSignedIn().test {
            // Signed out: nothing happens
            expectNoEvents()
            assertTrue(remote.pushes.isEmpty())

            // When
            signIn()

            // Then
            assertTrue(awaitItem().isSuccess)
            assertEquals("Vor dem Login", remote.rows.getValue(1).text)
            assertEquals(SyncStatus.SYNCED, local.answers.value.getValue(1).syncStatus)
        }
    }

    @Test
    fun `syncWhenSignedIn syncs at once when a user is already signed in`() = runTest {
        signIn()

        repository.syncWhenSignedIn().test {
            assertTrue(awaitItem().isSuccess)
        }
    }

    @Test
    fun `syncWhenSignedIn does not sync again when only the tokens are refreshed`() = runTest {
        signIn()

        repository.syncWhenSignedIn().test {
            awaitItem()

            // When: same user, new tokens
            sessions.session.value = AuthSession(accessToken = "neu", refreshToken = "neu", userId = "user-1", email = null)

            // Then
            expectNoEvents()
        }
    }

    @Test
    fun `syncWhenSignedIn reports a failed sync and keeps going`() = runTest {
        signIn()
        remote.error = IllegalStateException("offline")

        repository.syncWhenSignedIn().test {
            assertTrue(awaitItem().isFailure)

            // The next user signing in is synced again, with a working backend this time.
            remote.error = null
            sessions.session.value = null
            sessions.session.value = AuthSession("a", "r", userId = "user-2", email = null)
            assertTrue(awaitItem().isSuccess)
        }
    }

    @Test
    fun `sync failure keeps pending answers pending`() = runTest {
        // Given
        signIn()
        local.answers.value = mapOf(
            1 to AnswerDto(questionNumber = 1, text = "Lokal", updatedAtMillis = 1, syncStatus = SyncStatus.PENDING),
        )
        remote.error = IllegalStateException("offline")

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isFailure)
        assertEquals(SyncStatus.PENDING, local.answers.value.getValue(1).syncStatus)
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
