package com.pisa.app.feature.question.data.repository

import app.cash.turbine.test
import com.pisa.app.core.auth.AuthSession
import com.pisa.app.core.auth.FakeSessionStore
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.local.PublishedAnswerDto
import com.pisa.app.feature.question.data.mapper.toEntity
import com.pisa.app.feature.question.data.remote.AnswerRemoteDto
import com.pisa.app.feature.question.data.remote.PublishedAnswerRemoteDto
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.PublishedAnswer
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
        val result = repository.saveAnswer(questionNumber = 1, text = "Amanita muscaria", publish = false)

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
        repository.saveAnswer(questionNumber = 1, text = "Neu", publish = false)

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
        val result = repository.saveAnswer(questionNumber = 1, text = "Amanita muscaria", publish = false)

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
        val result = repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = false)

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
        val result = repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = false)

        // Then
        assertTrue(result.isFailure)
        assertNull(local.answers.value[1])
    }

    // ---------------------------------------------------------------------------------------------
    // Status (publishing and review)
    // ---------------------------------------------------------------------------------------------

    private fun stored(text: String, status: AnswerStatus, reason: String? = null) =
        AnswerDto(1, text, updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED, status = status, rejectionReason = reason)

    @Test
    fun `saveAnswer without publish stores a private answer`() = runTest {
        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = false)

        // Then
        assertEquals(AnswerStatus.PRIVATE, local.answers.value.getValue(1).status)
    }

    @Test
    fun `saveAnswer with publish sends a new answer to review`() = runTest {
        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = true)

        // Then
        assertEquals(
            AnswerDto(
                questionNumber = 1,
                text = "Antwort",
                updatedAtMillis = now.toEpochMilliseconds(),
                syncStatus = SyncStatus.PENDING,
                status = AnswerStatus.IN_REVIEW,
            ),
            local.answers.value[1],
        )
    }

    @Test
    fun `saveAnswer with unchanged text keeps a published answer published`() = runTest {
        // Given
        local.answers.value = mapOf(1 to stored("Antwort", AnswerStatus.PUBLISHED))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = true)

        // Then
        assertEquals(AnswerStatus.PUBLISHED, local.answers.value.getValue(1).status)
    }

    @Test
    fun `saveAnswer with unchanged text keeps a rejection and its reason`() = runTest {
        // Given
        local.answers.value = mapOf(1 to stored("Antwort", AnswerStatus.REJECTED, reason = "Fachlich falsch"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = true)

        // Then
        val answer = local.answers.value.getValue(1)
        assertEquals(AnswerStatus.REJECTED, answer.status)
        assertEquals("Fachlich falsch", answer.rejectionReason)
    }

    @Test
    fun `saveAnswer with changed text sends a published answer back to review`() = runTest {
        // Given
        local.answers.value = mapOf(1 to stored("Alt", AnswerStatus.PUBLISHED))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Neu", publish = true)

        // Then
        assertEquals(AnswerStatus.IN_REVIEW, local.answers.value.getValue(1).status)
    }

    @Test
    fun `saveAnswer with changed text sends a rejected answer back to review and drops the reason`() = runTest {
        // Given
        local.answers.value = mapOf(1 to stored("Alt", AnswerStatus.REJECTED, reason = "Fachlich falsch"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Verbessert", publish = true)

        // Then
        val answer = local.answers.value.getValue(1)
        assertEquals(AnswerStatus.IN_REVIEW, answer.status)
        assertNull(answer.rejectionReason)
    }

    @Test
    fun `saveAnswer without publish makes a published answer private and drops a reason`() = runTest {
        // Given
        local.answers.value = mapOf(1 to stored("Antwort", AnswerStatus.REJECTED, reason = "Fachlich falsch"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = false)

        // Then
        val answer = local.answers.value.getValue(1)
        assertEquals(AnswerStatus.PRIVATE, answer.status)
        assertNull(answer.rejectionReason)
    }

    @Test
    fun `observeAnswer includes the status and rejection reason`() = runTest {
        // Given
        local.answers.value = mapOf(1 to stored("Antwort", AnswerStatus.REJECTED, reason = "Fachlich falsch"))

        // When / Then
        repository.observeAnswer(1).test {
            val answer = awaitItem()!!
            assertEquals(AnswerStatus.REJECTED, answer.status)
            assertEquals("Fachlich falsch", answer.rejectionReason)
        }
    }

    @Test
    fun `sync pushes the status but never the rejection reason`() = runTest {
        // Given
        signIn()
        local.answers.value = mapOf(
            1 to stored("Antwort", AnswerStatus.REJECTED, reason = "Fachlich falsch").copy(syncStatus = SyncStatus.PENDING),
        )

        // When
        repository.sync()

        // Then: the push DTO has no reason at all; the status uses the backend's spelling
        assertEquals("rejected", remote.pushes.single().single().status)
    }

    @Test
    fun `saveAnswer making an answer private while signed in pushes private`() = runTest {
        // Given
        signIn()
        local.answers.value = mapOf(1 to stored("Antwort", AnswerStatus.PUBLISHED))

        // When
        val result = repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = false)

        // Then
        assertTrue(result.isSuccess)
        assertEquals("private", remote.pushes.single().single().status)
        assertEquals(SyncStatus.SYNCED, local.answers.value.getValue(1).syncStatus)
    }

    @Test
    fun `sync pulls the status and the rejection reason`() = runTest {
        // Given: a reviewer rejected the answer
        signIn()
        remote.rows[3] = remoteAnswer(number = 3, text = "Geteilt", updatedAtMillis = 5_000)
            .copy(status = "rejected", rejectionReason = "Fachlich falsch")

        // When
        repository.sync()

        // Then
        val answer = local.answers.value.getValue(3)
        assertEquals(AnswerStatus.REJECTED, answer.status)
        assertEquals("Fachlich falsch", answer.rejectionReason)
    }

    @Test
    fun `saveAnswer with changed text keeps the published version online during review`() = runTest {
        // Given
        local.answers.value = mapOf(1 to stored("Alt", AnswerStatus.PUBLISHED).copy(publishedText = "Alt"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Neu", publish = true)

        // Then
        val answer = local.answers.value.getValue(1)
        assertEquals(AnswerStatus.IN_REVIEW, answer.status)
        assertEquals("Alt", answer.publishedText)
        assertTrue(answer.toEntity().hasOlderPublishedVersion)
    }

    @Test
    fun `saveAnswer without publish takes the published version offline`() = runTest {
        // Given
        local.answers.value = mapOf(1 to stored("Alt", AnswerStatus.PUBLISHED).copy(publishedText = "Alt"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Alt", publish = false)

        // Then
        assertNull(local.answers.value.getValue(1).publishedText)
    }

    @Test
    fun `sync pulls the published version of an answer under review`() = runTest {
        // Given: a revision is in review, the approved version is still online
        signIn()
        remote.rows[3] = remoteAnswer(number = 3, text = "Neu", updatedAtMillis = 5_000)
            .copy(status = "in_review", publishedText = "Alt")

        // When
        repository.sync()

        // Then
        val answer = local.answers.value.getValue(3)
        assertEquals("Alt", answer.publishedText)
        assertTrue(answer.toEntity().hasOlderPublishedVersion)
    }

    @Test
    fun `sync pulls an unknown status as private`() = runTest {
        // Given
        signIn()
        remote.rows[3] = remoteAnswer(number = 3, text = "Antwort", updatedAtMillis = 5_000).copy(status = "archived")

        // When
        repository.sync()

        // Then
        assertEquals(AnswerStatus.PRIVATE, local.answers.value.getValue(3).status)
    }

    // ---------------------------------------------------------------------------------------------
    // Other users' published answers
    // ---------------------------------------------------------------------------------------------

    private fun publishedRemote(authorId: String, text: String, updatedAtMillis: Long) = PublishedAnswerRemoteDto(
        authorId = authorId,
        authorName = "Name $authorId",
        text = text,
        updatedAt = Instant.fromEpochMilliseconds(updatedAtMillis).toString(),
    )

    private fun publishedLocal(questionNumber: Int, authorId: String, text: String, updatedAtMillis: Long) =
        PublishedAnswerDto(
            questionNumber = questionNumber,
            authorId = authorId,
            authorName = "Name $authorId",
            text = text,
            updatedAtMillis = updatedAtMillis,
        )

    @Test
    fun `syncPublishedAnswers stores the pulled answers of the question`() = runTest {
        // Given: works signed out, too
        remote.publishedRows[1] = listOf(publishedRemote("user-2", "Antwort von 2", updatedAtMillis = 2_000))

        // When
        val result = repository.syncPublishedAnswers(1)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            listOf(publishedLocal(1, "user-2", "Antwort von 2", updatedAtMillis = 2_000)),
            local.published.value[1],
        )
    }

    @Test
    fun `syncPublishedAnswers removes answers that were withdrawn`() = runTest {
        // Given
        local.published.value = mapOf(
            1 to listOf(
                publishedLocal(1, "user-2", "Bleibt", updatedAtMillis = 2_000),
                publishedLocal(1, "user-3", "Zurückgezogen", updatedAtMillis = 3_000),
            ),
        )
        remote.publishedRows[1] = listOf(publishedRemote("user-2", "Bleibt", updatedAtMillis = 2_000))

        // When
        repository.syncPublishedAnswers(1)

        // Then
        assertEquals(listOf("user-2"), local.published.value.getValue(1).map { it.authorId })
    }

    @Test
    fun `syncPublishedAnswers failure keeps the cached answers`() = runTest {
        // Given
        val cached = listOf(publishedLocal(1, "user-2", "Gespeichert", updatedAtMillis = 2_000))
        local.published.value = mapOf(1 to cached)
        remote.error = IllegalStateException("offline")

        // When
        val result = repository.syncPublishedAnswers(1)

        // Then
        assertTrue(result.isFailure)
        assertEquals(cached, local.published.value[1])
    }

    @Test
    fun `observePublishedAnswers maps the cached answers newest first`() = runTest {
        // Given
        local.published.value = mapOf(
            1 to listOf(
                publishedLocal(1, "user-2", "Älter", updatedAtMillis = 1_000),
                publishedLocal(1, "user-3", "Neuer", updatedAtMillis = 2_000),
            ),
        )

        // When / Then
        repository.observePublishedAnswers(1).test {
            assertEquals(
                listOf(
                    PublishedAnswer(1, "user-3", "Name user-3", "Neuer", Instant.fromEpochMilliseconds(2_000)),
                    PublishedAnswer(1, "user-2", "Name user-2", "Älter", Instant.fromEpochMilliseconds(1_000)),
                ),
                awaitItem(),
            )
        }
    }

    @Test
    fun `observePublishedAnswers leaves out the signed-in users own answer`() = runTest {
        // Given: the cache was pulled while signed out and contains the user's own answer
        local.published.value = mapOf(
            1 to listOf(
                publishedLocal(1, "user-1", "Eigene", updatedAtMillis = 1_000),
                publishedLocal(1, "user-2", "Fremde", updatedAtMillis = 2_000),
            ),
        )

        repository.observePublishedAnswers(1).test {
            assertEquals(listOf("user-1", "user-2").sorted(), awaitItem().map { it.authorId }.sorted())

            // When
            signIn()

            // Then
            assertEquals(listOf("user-2"), awaitItem().map { it.authorId })
        }
    }
}
