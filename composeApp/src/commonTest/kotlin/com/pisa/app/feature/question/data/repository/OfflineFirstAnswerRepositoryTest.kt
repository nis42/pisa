package com.pisa.app.feature.question.data.repository

import app.cash.turbine.test
import com.pisa.app.core.auth.AuthSession
import com.pisa.app.core.auth.FakeSessionStore
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.data.local.AnswerDto
import com.pisa.app.feature.question.data.local.PublishedAnswerCountDto
import com.pisa.app.feature.question.data.local.PublishedAnswerDto
import com.pisa.app.feature.question.data.mapper.toEntity
import com.pisa.app.feature.question.data.remote.AnswerRemoteDto
import com.pisa.app.feature.question.data.remote.AnswerReportRemoteDto
import com.pisa.app.feature.question.data.remote.PublishedAnswerCountRemoteDto
import com.pisa.app.feature.question.data.remote.PublishedAnswerRemoteDto
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.MyReport
import com.pisa.app.feature.question.domain.entity.PublishedAnswer
import com.pisa.app.feature.question.domain.entity.ReportLimitReachedException
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.feature.question.fake.FakeAnswerLocalDataSource
import com.pisa.app.feature.question.fake.FakeAnswerRemoteDataSource
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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

    private val user = "user-1"
    private val guest = AnswerDto.GUEST_OWNER

    private fun signIn(userId: String = user) {
        sessions.session.value = AuthSession(accessToken = "token", refreshToken = "refresh", userId = userId, email = null)
    }

    private fun signOut() {
        sessions.session.value = null
    }

    /** A local answer of [owner]. */
    private fun row(
        number: Int,
        text: String,
        updatedAtMillis: Long,
        syncStatus: SyncStatus,
        owner: String,
        status: AnswerStatus = AnswerStatus.PRIVATE,
        rejectionReason: String? = null,
        publishedText: String? = null,
    ) = AnswerDto(
        questionNumber = number,
        text = text,
        updatedAtMillis = updatedAtMillis,
        syncStatus = syncStatus,
        status = status,
        rejectionReason = rejectionReason,
        publishedText = publishedText,
        ownerId = owner,
    )

    private fun remoteAnswer(number: Int, text: String, updatedAtMillis: Long) = AnswerRemoteDto(
        userId = user,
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
        // Given: signed out, so the guest's answers are shown
        local.put(row(1, "Antwort", updatedAtMillis = 42, syncStatus = SyncStatus.SYNCED, owner = guest))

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
        local.put(
            row(1, "Eins", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED, owner = guest),
            row(2, "Zwei", updatedAtMillis = 2, syncStatus = SyncStatus.PENDING, owner = guest),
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
            row(1, "Amanita muscaria", now.toEpochMilliseconds(), SyncStatus.PENDING, owner = guest),
            local.stored(guest, 1),
        )
    }

    @Test
    fun `saveAnswer overwrites a synced answer and marks it pending again`() = runTest {
        // Given
        local.put(row(1, "Alt", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED, owner = guest))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Neu", publish = false)

        // Then
        val stored = local.stored(guest, 1)!!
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
        assertEquals(SyncStatus.SYNCED, local.stored(user, 1)?.syncStatus)
        assertEquals("Amanita muscaria", remote.rows.getValue(1).text)
        assertEquals(user, remote.rows.getValue(1).userId)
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
        assertEquals(SyncStatus.PENDING, local.stored(user, 1)?.syncStatus)
    }

    @Test
    fun `sync does nothing while signed out and keeps pending answers`() = runTest {
        // Given
        local.put(row(1, "Lokal", updatedAtMillis = 1, syncStatus = SyncStatus.PENDING, owner = guest))

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertTrue(remote.pushes.isEmpty())
        assertEquals(SyncStatus.PENDING, local.stored(guest, 1)?.syncStatus)
    }

    @Test
    fun `sync pushes pending answers before pulling`() = runTest {
        // Given: a pending local answer to a question that also has an older remote answer
        signIn()
        local.put(row(1, "Lokal neu", updatedAtMillis = 2_000, syncStatus = SyncStatus.PENDING, owner = user))
        remote.rows[1] = remoteAnswer(number = 1, text = "Remote alt", updatedAtMillis = 1_000)

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isSuccess)
        assertEquals("Lokal neu", remote.rows.getValue(1).text)
        assertEquals(row(1, "Lokal neu", 2_000, SyncStatus.SYNCED, owner = user), local.stored(user, 1))
    }

    @Test
    fun `sync pulls remote answers that do not exist locally as synced into the users account`() = runTest {
        // Given
        signIn()
        remote.rows[3] = remoteAnswer(number = 3, text = "Von anderem Gerät", updatedAtMillis = 5_000)

        // When
        repository.sync()

        // Then
        assertEquals(row(3, "Von anderem Gerät", 5_000, SyncStatus.SYNCED, owner = user), local.stored(user, 3))
        assertNull(local.stored(guest, 3))
    }

    @Test
    fun `sync replaces an older synced answer with a newer remote one`() = runTest {
        // Given
        signIn()
        local.put(row(1, "Alt", updatedAtMillis = 1_000, syncStatus = SyncStatus.SYNCED, owner = user))
        remote.rows[1] = remoteAnswer(number = 1, text = "Neuer von anderem Gerät", updatedAtMillis = 2_000)

        // When
        repository.sync()

        // Then
        assertEquals("Neuer von anderem Gerät", local.stored(user, 1)?.text)
    }

    @Test
    fun `sync never overwrites an answer that changed while it was being pushed`() = runTest {
        // Given: the user edits the answer after it was pushed but before it is marked synced
        signIn()
        val pushed = row(1, "Gepusht", updatedAtMillis = 1_000, syncStatus = SyncStatus.PENDING, owner = user)
        local.put(pushed)
        local.beforeMarkSynced = {
            local.put(pushed.copy(text = "Danach bearbeitet", updatedAtMillis = 2_000))
        }

        // When
        repository.sync()

        // Then: the edit stays pending and the pull did not overwrite it
        assertEquals(row(1, "Danach bearbeitet", 2_000, SyncStatus.PENDING, owner = user), local.stored(user, 1))
    }

    @Test
    fun `syncWhenSignedIn pushes answers noted while signed out once a user signs in`() = runTest {
        // Given: an answer written before there was an account
        local.put(row(1, "Vor dem Login", updatedAtMillis = 1_000, syncStatus = SyncStatus.PENDING, owner = guest))

        repository.syncWhenSignedIn().test {
            // Signed out: nothing happens
            expectNoEvents()
            assertTrue(remote.pushes.isEmpty())

            // When
            signIn()

            // Then: the account adopted it
            assertTrue(awaitItem().isSuccess)
            assertEquals("Vor dem Login", remote.rows.getValue(1).text)
            assertEquals(SyncStatus.SYNCED, local.stored(user, 1)?.syncStatus)
            assertNull(local.stored(guest, 1))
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
            sessions.session.value = AuthSession(accessToken = "neu", refreshToken = "neu", userId = user, email = null)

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
            signOut()
            signIn("user-2")
            assertTrue(awaitItem().isSuccess)
        }
    }

    @Test
    fun `sync failure keeps pending answers pending`() = runTest {
        // Given
        signIn()
        local.put(row(1, "Lokal", updatedAtMillis = 1, syncStatus = SyncStatus.PENDING, owner = user))
        remote.error = IllegalStateException("offline")

        // When
        val result = repository.sync()

        // Then
        assertTrue(result.isFailure)
        assertEquals(SyncStatus.PENDING, local.stored(user, 1)?.syncStatus)
    }

    @Test
    fun `saveAnswer fails when the local write fails`() = runTest {
        // Given
        local.upsertError = IllegalStateException("disk full")

        // When
        val result = repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = false)

        // Then
        assertTrue(result.isFailure)
        assertNull(local.stored(guest, 1))
    }

    // ---------------------------------------------------------------------------------------------
    // Answers per account
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `saveAnswer while signed out stores a guest answer`() = runTest {
        // When
        repository.saveAnswer(questionNumber = 1, text = "Als Gast", publish = false)

        // Then
        assertEquals(guest, local.stored(guest, 1)?.ownerId)
        assertNull(local.stored(user, 1))
    }

    @Test
    fun `saveAnswer while signed in stores the answer under the user`() = runTest {
        // Given: offline, so the answer stays as it was saved
        signIn()
        remote.error = IllegalStateException("offline")

        // When
        repository.saveAnswer(questionNumber = 1, text = "Mit Konto", publish = false)

        // Then
        assertEquals("Mit Konto", local.stored(user, 1)?.text)
        assertNull(local.stored(guest, 1))
    }

    @Test
    fun `saveAnswer only sees the current accounts answer`() = runTest {
        // Given: another account published its answer to the same question on this device
        local.put(row(1, "Fremd", 1, SyncStatus.SYNCED, owner = "user-2", status = AnswerStatus.PUBLISHED))

        // When: the guest saves the same text with publish
        repository.saveAnswer(questionNumber = 1, text = "Fremd", publish = true)

        // Then: a new submission for the guest, the other account's row is untouched
        assertEquals(AnswerStatus.IN_REVIEW, local.stored(guest, 1)?.status)
        assertEquals(AnswerStatus.PUBLISHED, local.stored("user-2", 1)?.status)
    }

    @Test
    fun `observeAnswer shows only the signed-in users answer and switches with the session`() = runTest {
        // Given
        local.put(
            row(1, "Gast", 1, SyncStatus.PENDING, owner = guest),
            row(1, "Konto", 1, SyncStatus.SYNCED, owner = user),
        )

        repository.observeAnswer(1).test {
            assertEquals("Gast", awaitItem()?.text)

            // When / Then
            signIn()
            assertEquals("Konto", awaitItem()?.text)

            signOut()
            assertEquals("Gast", awaitItem()?.text)
        }
    }

    @Test
    fun `observeAnswers shows only the signed-in users answers`() = runTest {
        // Given
        signIn()
        local.put(
            row(1, "Gast", 1, SyncStatus.PENDING, owner = guest),
            row(2, "Konto", 1, SyncStatus.SYNCED, owner = user),
            row(3, "Anderes Konto", 1, SyncStatus.SYNCED, owner = "user-2"),
        )

        // When / Then
        repository.observeAnswers(listOf(1, 2, 3)).test {
            assertEquals(listOf("Konto"), awaitItem().map { it.text })
        }
    }

    @Test
    fun `another accounts answers stay hidden and are not pushed`() = runTest {
        // Given: user-2 left a pending answer on this device
        local.put(row(1, "Von user-2", 1, SyncStatus.PENDING, owner = "user-2"))
        signIn()

        // When
        repository.sync()

        // Then
        repository.observeAnswer(1).test {
            assertNull(awaitItem())
        }
        assertTrue(remote.pushes.isEmpty())
        assertEquals(SyncStatus.PENDING, local.stored("user-2", 1)?.syncStatus)
    }

    @Test
    fun `sync adopts guest answers and pushes them`() = runTest {
        // Given
        local.put(row(1, "Als Gast", 1_000, SyncStatus.SYNCED, owner = guest))
        signIn()

        // When
        val result = repository.sync()

        // Then: even a guest answer that was never pending is uploaded to the account
        assertTrue(result.isSuccess)
        assertEquals("Als Gast", remote.pushes.single().single().text)
        assertEquals(row(1, "Als Gast", 1_000, SyncStatus.SYNCED, owner = user), local.stored(user, 1))
        assertNull(local.stored(guest, 1))
    }

    @Test
    fun `adoption keeps the newer of the guest and the accounts answer`() = runTest {
        // Given: question 1 newer as guest, question 2 newer in the account
        local.put(
            row(1, "Gast neu", 2_000, SyncStatus.PENDING, owner = guest),
            row(1, "Konto alt", 1_000, SyncStatus.SYNCED, owner = user),
            row(2, "Gast alt", 1_000, SyncStatus.PENDING, owner = guest),
            row(2, "Konto neu", 2_000, SyncStatus.SYNCED, owner = user),
        )
        signIn()

        // When
        repository.sync()

        // Then
        assertEquals("Gast neu", local.stored(user, 1)?.text)
        assertEquals("Konto neu", local.stored(user, 2)?.text)
        assertEquals(listOf("Gast neu"), remote.pushes.single().map { it.text })
        assertNull(local.stored(guest, 1))
        assertNull(local.stored(guest, 2))
    }

    // ---------------------------------------------------------------------------------------------
    // Status (publishing and review); signed out, so the answers are the guest's
    // ---------------------------------------------------------------------------------------------

    private fun stored(text: String, status: AnswerStatus, reason: String? = null, owner: String = guest) =
        row(1, text, updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED, owner = owner, status = status, rejectionReason = reason)

    @Test
    fun `saveAnswer without publish stores a private answer`() = runTest {
        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = false)

        // Then
        assertEquals(AnswerStatus.PRIVATE, local.stored(guest, 1)?.status)
    }

    @Test
    fun `saveAnswer with publish sends a new answer to review`() = runTest {
        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = true)

        // Then
        assertEquals(
            row(1, "Antwort", now.toEpochMilliseconds(), SyncStatus.PENDING, owner = guest, status = AnswerStatus.IN_REVIEW),
            local.stored(guest, 1),
        )
    }

    @Test
    fun `saveAnswer with unchanged text keeps a published answer published`() = runTest {
        // Given
        local.put(stored("Antwort", AnswerStatus.PUBLISHED))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = true)

        // Then
        assertEquals(AnswerStatus.PUBLISHED, local.stored(guest, 1)?.status)
    }

    @Test
    fun `saveAnswer with unchanged text keeps a rejection and its reason`() = runTest {
        // Given
        local.put(stored("Antwort", AnswerStatus.REJECTED, reason = "Fachlich falsch"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = true)

        // Then
        val answer = local.stored(guest, 1)!!
        assertEquals(AnswerStatus.REJECTED, answer.status)
        assertEquals("Fachlich falsch", answer.rejectionReason)
    }

    @Test
    fun `saveAnswer with changed text sends a published answer back to review`() = runTest {
        // Given
        local.put(stored("Alt", AnswerStatus.PUBLISHED))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Neu", publish = true)

        // Then
        assertEquals(AnswerStatus.IN_REVIEW, local.stored(guest, 1)?.status)
    }

    @Test
    fun `saveAnswer with changed text sends a rejected answer back to review and drops the reason`() = runTest {
        // Given
        local.put(stored("Alt", AnswerStatus.REJECTED, reason = "Fachlich falsch"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Verbessert", publish = true)

        // Then
        val answer = local.stored(guest, 1)!!
        assertEquals(AnswerStatus.IN_REVIEW, answer.status)
        assertNull(answer.rejectionReason)
    }

    @Test
    fun `saveAnswer without publish makes a published answer private and drops a reason`() = runTest {
        // Given
        local.put(stored("Antwort", AnswerStatus.REJECTED, reason = "Fachlich falsch"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = false)

        // Then
        val answer = local.stored(guest, 1)!!
        assertEquals(AnswerStatus.PRIVATE, answer.status)
        assertNull(answer.rejectionReason)
    }

    @Test
    fun `observeAnswer includes the status and rejection reason`() = runTest {
        // Given
        local.put(stored("Antwort", AnswerStatus.REJECTED, reason = "Fachlich falsch"))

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
        local.put(
            stored("Antwort", AnswerStatus.REJECTED, reason = "Fachlich falsch", owner = user)
                .copy(syncStatus = SyncStatus.PENDING),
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
        local.put(stored("Antwort", AnswerStatus.PUBLISHED, owner = user))

        // When
        val result = repository.saveAnswer(questionNumber = 1, text = "Antwort", publish = false)

        // Then
        assertTrue(result.isSuccess)
        assertEquals("private", remote.pushes.single().single().status)
        assertEquals(SyncStatus.SYNCED, local.stored(user, 1)?.syncStatus)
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
        val answer = local.stored(user, 3)!!
        assertEquals(AnswerStatus.REJECTED, answer.status)
        assertEquals("Fachlich falsch", answer.rejectionReason)
    }

    @Test
    fun `saveAnswer with changed text keeps the published version online during review`() = runTest {
        // Given
        local.put(stored("Alt", AnswerStatus.PUBLISHED).copy(publishedText = "Alt"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Neu", publish = true)

        // Then
        val answer = local.stored(guest, 1)!!
        assertEquals(AnswerStatus.IN_REVIEW, answer.status)
        assertEquals("Alt", answer.publishedText)
        assertTrue(answer.toEntity().hasOlderPublishedVersion)
    }

    @Test
    fun `saveAnswer without publish takes the published version offline`() = runTest {
        // Given
        local.put(stored("Alt", AnswerStatus.PUBLISHED).copy(publishedText = "Alt"))

        // When
        repository.saveAnswer(questionNumber = 1, text = "Alt", publish = false)

        // Then
        assertNull(local.stored(guest, 1)?.publishedText)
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
        val answer = local.stored(user, 3)!!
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
        assertEquals(AnswerStatus.PRIVATE, local.stored(user, 3)?.status)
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

    // ---------------------------------------------------------------------------------------------
    // Reporting
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `reportAnswer sends the report in the backends spelling`() = runTest {
        // When
        val result = repository.reportAnswer(1, "user-2", ReportReason.WRONG_OR_DANGEROUS, comment = "Giftig!")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(
            listOf(AnswerReportRemoteDto(authorId = "user-2", questionNumber = 1, reason = "wrong_or_dangerous", comment = "Giftig!")),
            remote.reports,
        )
    }

    @Test
    fun `reportAnswer maps every reason`() = runTest {
        ReportReason.entries.forEach { reason -> repository.reportAnswer(1, "user-2", reason, comment = null) }

        assertEquals(listOf("inappropriate", "wrong_or_dangerous", "spam", "other"), remote.reports.map { it.reason })
    }

    @Test
    fun `reportAnswer sends a blank comment as none`() = runTest {
        repository.reportAnswer(1, "user-2", ReportReason.SPAM, comment = "   ")
        repository.reportAnswer(1, "user-3", ReportReason.SPAM, comment = null)

        assertEquals(listOf<String?>(null, null), remote.reports.map { it.comment })
    }

    @Test
    fun `reportAnswer keeps the answer visible and marks it with the trimmed report`() = runTest {
        // Given
        val other = publishedLocal(1, "user-3", "Bleibt", updatedAtMillis = 2_000)
        local.published.value = mapOf(1 to listOf(publishedLocal(1, "user-2", "Gemeldet", updatedAtMillis = 1_000), other))

        // When
        repository.reportAnswer(1, "user-2", ReportReason.INAPPROPRIATE, comment = "  Beleidigend ")

        // Then
        val cached = local.published.value.getValue(1)
        assertEquals(
            publishedLocal(1, "user-2", "Gemeldet", updatedAtMillis = 1_000)
                .copy(myReportReason = ReportReason.INAPPROPRIATE, myReportComment = "Beleidigend"),
            cached.first { it.authorId == "user-2" },
        )
        assertEquals(other, cached.first { it.authorId == "user-3" })
    }

    @Test
    fun `reportAnswer marks a report with a blank comment without a comment`() = runTest {
        // Given
        local.published.value = mapOf(1 to listOf(publishedLocal(1, "user-2", "Antwort", updatedAtMillis = 1_000)))

        // When
        repository.reportAnswer(1, "user-2", ReportReason.SPAM, comment = "   ")

        // Then
        val cached = local.published.value.getValue(1).single()
        assertEquals(ReportReason.SPAM, cached.myReportReason)
        assertNull(cached.myReportComment)
    }

    @Test
    fun `a failed report leaves the answer unmarked`() = runTest {
        // Given
        val cached = listOf(publishedLocal(1, "user-2", "Antwort", updatedAtMillis = 1_000))
        local.published.value = mapOf(1 to cached)
        remote.reportError = ReportLimitReachedException()

        // When
        val result = repository.reportAnswer(1, "user-2", ReportReason.SPAM, comment = null)

        // Then
        assertIs<ReportLimitReachedException>(result.exceptionOrNull())
        assertEquals(cached, local.published.value[1])
    }

    @Test
    fun `observePublishedAnswers exposes the users report`() = runTest {
        // Given
        local.published.value = mapOf(1 to listOf(publishedLocal(1, "user-2", "Antwort", updatedAtMillis = 1_000)))
        repository.reportAnswer(1, "user-2", ReportReason.WRONG_OR_DANGEROUS, comment = "Giftig")

        // When / Then
        repository.observePublishedAnswers(1).test {
            assertEquals(MyReport(ReportReason.WRONG_OR_DANGEROUS, "Giftig"), awaitItem().single().myReport)
        }
    }

    @Test
    fun `syncPublishedAnswers pulls the users own report of an answer`() = runTest {
        // Given: reported earlier, e.g. on another device
        remote.publishedRows[1] = listOf(
            publishedRemote("user-2", "Gemeldet", updatedAtMillis = 1_000)
                .copy(myReportReason = "wrong_or_dangerous", myReportComment = "Giftig"),
            publishedRemote("user-3", "Nicht gemeldet", updatedAtMillis = 2_000),
            publishedRemote("user-4", "Neuer Grund", updatedAtMillis = 3_000).copy(myReportReason = "harassment"),
        )

        // When
        repository.syncPublishedAnswers(1)

        // Then: an unknown reason still marks the answer
        repository.observePublishedAnswers(1).test {
            val reports = awaitItem().associate { it.authorId to it.myReport }
            assertEquals(MyReport(ReportReason.WRONG_OR_DANGEROUS, "Giftig"), reports["user-2"])
            assertNull(reports["user-3"])
            assertEquals(MyReport(ReportReason.OTHER, comment = null), reports["user-4"])
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Published answer counts
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `observePublishedAnswerCounts maps the cached counts by question`() = runTest {
        // Given
        local.publishedCounts.value = listOf(PublishedAnswerCountDto(3, 2), PublishedAnswerCountDto(7, 1))

        // When / Then
        repository.observePublishedAnswerCounts().test {
            assertEquals(mapOf(3 to 2, 7 to 1), awaitItem())
        }
    }

    @Test
    fun `syncPublishedAnswerCounts replaces all cached counts`() = runTest {
        // Given: question 5 lost its last published answer, question 3 got one more
        local.publishedCounts.value = listOf(PublishedAnswerCountDto(3, 1), PublishedAnswerCountDto(5, 1))
        remote.publishedCounts += listOf(PublishedAnswerCountRemoteDto(3, 2), PublishedAnswerCountRemoteDto(7, 1))

        // When
        val result = repository.syncPublishedAnswerCounts()

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(PublishedAnswerCountDto(3, 2), PublishedAnswerCountDto(7, 1)), local.publishedCounts.value)
    }

    @Test
    fun `syncPublishedAnswerCounts failure keeps the cached counts`() = runTest {
        // Given
        val cached = listOf(PublishedAnswerCountDto(3, 1))
        local.publishedCounts.value = cached
        remote.error = IllegalStateException("offline")

        // When
        val result = repository.syncPublishedAnswerCounts()

        // Then
        assertTrue(result.isFailure)
        assertEquals(cached, local.publishedCounts.value)
    }

    @Test
    fun `observePublishedAnswers leaves out the signed-in users own answer`() = runTest {
        // Given: the cache was pulled while signed out and contains the user's own answer
        local.published.value = mapOf(
            1 to listOf(
                publishedLocal(1, user, "Eigene", updatedAtMillis = 1_000),
                publishedLocal(1, "user-2", "Fremde", updatedAtMillis = 2_000),
            ),
        )

        repository.observePublishedAnswers(1).test {
            assertEquals(listOf(user, "user-2").sorted(), awaitItem().map { it.authorId }.sorted())

            // When
            signIn()

            // Then
            assertEquals(listOf("user-2"), awaitItem().map { it.authorId })
        }
    }
}
