package com.pisa.app.feature.question.data.local

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.database.AppDatabase
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Runs the real Room DAO SQL against an in-memory SQLite database (JVM only). */
class AnswerDaoTest {

    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val dao = database.answerDao()

    private val user = "user-1"
    private val guest = AnswerDto.GUEST_OWNER

    @AfterTest
    fun tearDown() {
        database.close()
    }

    private fun answer(
        number: Int,
        text: String,
        updatedAtMillis: Long,
        syncStatus: SyncStatus,
        owner: String = user,
        status: AnswerStatus = AnswerStatus.PRIVATE,
        rejectionReason: String? = null,
    ) = AnswerDto(
        questionNumber = number,
        text = text,
        updatedAtMillis = updatedAtMillis,
        syncStatus = syncStatus,
        status = status,
        rejectionReason = rejectionReason,
        ownerId = owner,
    )

    @Test
    fun `observe is null when no answer was stored`() = runTest {
        assertNull(dao.observe(user, 1).first())
    }

    @Test
    fun `upsert stores the answer including its sync status`() = runTest {
        // Given
        val answer = answer(1, "Antwort", updatedAtMillis = 42, syncStatus = SyncStatus.PENDING)

        // When
        dao.upsert(answer)

        // Then
        assertEquals(answer, dao.observe(user, 1).first())
    }

    @Test
    fun `upsert replaces the answer of the same owner to the same question`() = runTest {
        // Given
        dao.upsert(answer(1, "Alt", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED))
        val updated = answer(1, "Neu", updatedAtMillis = 2, syncStatus = SyncStatus.PENDING)

        // When
        dao.upsert(updated)

        // Then
        assertEquals(updated, dao.observe(user, 1).first())
    }

    @Test
    fun `answers survive a catalog update that removes their question`() = runTest {
        // Given
        val questions = database.questionDao()
        questions.replaceCatalog(version = 1, questions = listOf(QuestionDto(number = 1, text = "Frage", points = 1)))
        val answer = answer(1, "Antwort", updatedAtMillis = 1, syncStatus = SyncStatus.PENDING)
        dao.upsert(answer)

        // When
        questions.replaceCatalog(version = 2, questions = listOf(QuestionDto(number = 2, text = "Andere", points = 1)))

        // Then
        assertEquals(answer, dao.observe(user, 1).first())
    }

    @Test
    fun `observeAll returns the stored answers to the given questions only`() = runTest {
        // Given
        val first = answer(1, "Eins", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED)
        val third = answer(3, "Drei", updatedAtMillis = 3, syncStatus = SyncStatus.PENDING)
        dao.upsert(first)
        dao.upsert(answer(2, "Zwei", updatedAtMillis = 2, syncStatus = SyncStatus.SYNCED))
        dao.upsert(third)

        // When
        val answers = dao.observeAll(user, listOf(1, 3, 4)).first()

        // Then
        assertEquals(setOf(first, third), answers.toSet())
    }

    @Test
    fun `a stored answer is private and belongs to the guest by default`() = runTest {
        // When
        dao.upsert(AnswerDto(1, "Antwort", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED))

        // Then
        val stored = dao.get(guest, 1)
        assertEquals(AnswerStatus.PRIVATE, stored?.status)
        assertNull(stored?.rejectionReason)
        assertEquals(guest, stored?.ownerId)
    }

    @Test
    fun `upsert stores the status and the rejection reason`() = runTest {
        // Given
        val answer = answer(
            1,
            "Antwort",
            updatedAtMillis = 1,
            syncStatus = SyncStatus.SYNCED,
            status = AnswerStatus.REJECTED,
            rejectionReason = "Fachlich falsch",
        )

        // When
        dao.upsert(answer)

        // Then
        assertEquals(answer, dao.get(user, 1))
    }

    @Test
    fun `markSynced marks the pushed version as synced`() = runTest {
        // Given
        dao.upsert(answer(1, "Antwort", 5, SyncStatus.PENDING, status = AnswerStatus.IN_REVIEW))

        // When
        dao.markSynced(user, questionNumber = 1, text = "Antwort", updatedAtMillis = 5, status = AnswerStatus.IN_REVIEW)

        // Then
        assertEquals(SyncStatus.SYNCED, dao.get(user, 1)?.syncStatus)
    }

    @Test
    fun `markSynced keeps the answer pending when its status changed since the push`() = runTest {
        // Given: pushed as private, then submitted in the same millisecond
        dao.upsert(answer(1, "Antwort", 5, SyncStatus.PENDING, status = AnswerStatus.IN_REVIEW))

        // When
        dao.markSynced(user, questionNumber = 1, text = "Antwort", updatedAtMillis = 5, status = AnswerStatus.PRIVATE)

        // Then
        assertEquals(SyncStatus.PENDING, dao.get(user, 1)?.syncStatus)
    }

    @Test
    fun `upsertSyncedIfNotPending stores the pulled review result`() = runTest {
        // Given: submitted and synced
        dao.upsert(answer(1, "Antwort", 1, SyncStatus.SYNCED, status = AnswerStatus.IN_REVIEW))

        // When: a reviewer rejected it
        dao.upsertSyncedIfNotPending(
            user,
            listOf(answer(1, "Antwort", 2, SyncStatus.SYNCED, status = AnswerStatus.REJECTED, rejectionReason = "Falsch")),
        )

        // Then
        assertEquals(AnswerStatus.REJECTED, dao.get(user, 1)?.status)
        assertEquals("Falsch", dao.get(user, 1)?.rejectionReason)
    }

    // ---------------------------------------------------------------------------------------------
    // Answers per account
    // ---------------------------------------------------------------------------------------------

    @Test
    fun `answers of different owners to the same question are stored side by side`() = runTest {
        // Given
        val guestAnswer = answer(1, "Gast", 1, SyncStatus.PENDING, owner = guest)
        val userAnswer = answer(1, "Konto", 2, SyncStatus.SYNCED, owner = user)
        val otherAnswer = answer(1, "Anderes Konto", 3, SyncStatus.SYNCED, owner = "user-2")

        // When
        dao.upsert(guestAnswer)
        dao.upsert(userAnswer)
        dao.upsert(otherAnswer)

        // Then
        assertEquals(guestAnswer, dao.observe(guest, 1).first())
        assertEquals(userAnswer, dao.get(user, 1))
        assertEquals(otherAnswer, dao.get("user-2", 1))
    }

    @Test
    fun `observeAll returns only the answers of the owner`() = runTest {
        // Given
        val userAnswer = answer(1, "Konto", 1, SyncStatus.SYNCED, owner = user)
        dao.upsert(userAnswer)
        dao.upsert(answer(2, "Gast", 1, SyncStatus.SYNCED, owner = guest))
        dao.upsert(answer(3, "Anderes Konto", 1, SyncStatus.SYNCED, owner = "user-2"))

        // When / Then
        assertEquals(listOf(userAnswer), dao.observeAll(user, listOf(1, 2, 3)).first())
    }

    @Test
    fun `getPending returns only the pending answers of the owner`() = runTest {
        // Given
        val pending = answer(1, "Offen", 1, SyncStatus.PENDING, owner = user)
        dao.upsert(pending)
        dao.upsert(answer(2, "Synchron", 1, SyncStatus.SYNCED, owner = user))
        dao.upsert(answer(3, "Gast offen", 1, SyncStatus.PENDING, owner = guest))
        dao.upsert(answer(4, "Fremd offen", 1, SyncStatus.PENDING, owner = "user-2"))

        // When / Then
        assertEquals(listOf(pending), dao.getPending(user))
    }

    @Test
    fun `markSynced only touches the answer of the given owner`() = runTest {
        // Given: two accounts with the very same pending answer
        dao.upsert(answer(1, "Antwort", 5, SyncStatus.PENDING, owner = user))
        dao.upsert(answer(1, "Antwort", 5, SyncStatus.PENDING, owner = "user-2"))

        // When
        dao.markSynced(user, questionNumber = 1, text = "Antwort", updatedAtMillis = 5, status = AnswerStatus.PRIVATE)

        // Then
        assertEquals(SyncStatus.SYNCED, dao.get(user, 1)?.syncStatus)
        assertEquals(SyncStatus.PENDING, dao.get("user-2", 1)?.syncStatus)
    }

    @Test
    fun `upsertSyncedIfNotPending stores the pulled answers under the owner`() = runTest {
        // Given: pulled rows arrive with the default owner
        val pulled = AnswerDto(1, "Vom Server", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED)

        // When
        dao.upsertSyncedIfNotPending(user, listOf(pulled))

        // Then
        assertEquals(pulled.copy(ownerId = user), dao.get(user, 1))
        assertNull(dao.get(guest, 1))
    }

    @Test
    fun `upsertSyncedIfNotPending compares with the owners answer only`() = runTest {
        // Given: the guest has a pending answer, the account has none yet
        dao.upsert(answer(1, "Gast offen", 9, SyncStatus.PENDING, owner = guest))

        // When
        dao.upsertSyncedIfNotPending(user, listOf(answer(1, "Vom Server", 1, SyncStatus.SYNCED)))

        // Then: both stay as they are, side by side
        assertEquals("Vom Server", dao.get(user, 1)?.text)
        assertEquals("Gast offen", dao.get(guest, 1)?.text)
    }

    @Test
    fun `upsertSyncedIfNotPending never overwrites a pending answer of the owner`() = runTest {
        // Given
        val pending = answer(1, "Lokal", 1, SyncStatus.PENDING)
        dao.upsert(pending)

        // When
        dao.upsertSyncedIfNotPending(user, listOf(answer(1, "Neuer vom Server", 2, SyncStatus.SYNCED)))

        // Then
        assertEquals(pending, dao.get(user, 1))
    }

    @Test
    fun `adoptGuestAnswers moves guest answers to the account as pending`() = runTest {
        // Given: even a guest answer marked synced must be uploaded to the account
        dao.upsert(answer(1, "Als Gast", 1_000, SyncStatus.SYNCED, owner = guest, status = AnswerStatus.IN_REVIEW))

        // When
        dao.adoptGuestAnswers(user)

        // Then
        assertEquals(
            answer(1, "Als Gast", 1_000, SyncStatus.PENDING, owner = user, status = AnswerStatus.IN_REVIEW),
            dao.get(user, 1),
        )
        assertTrue(dao.getGuestAnswers().isEmpty())
    }

    @Test
    fun `adoptGuestAnswers keeps the newer answer per question`() = runTest {
        // Given: question 1 newer as guest, question 2 newer in the account, question 3 equally old
        dao.upsert(answer(1, "Gast neu", 2_000, SyncStatus.PENDING, owner = guest))
        dao.upsert(answer(1, "Konto alt", 1_000, SyncStatus.SYNCED, owner = user))
        dao.upsert(answer(2, "Gast alt", 1_000, SyncStatus.PENDING, owner = guest))
        val newerOwn = answer(2, "Konto neu", 2_000, SyncStatus.SYNCED, owner = user)
        dao.upsert(newerOwn)
        dao.upsert(answer(3, "Gast gleich", 1_000, SyncStatus.PENDING, owner = guest))
        val equalOwn = answer(3, "Konto gleich", 1_000, SyncStatus.SYNCED, owner = user)
        dao.upsert(equalOwn)

        // When
        dao.adoptGuestAnswers(user)

        // Then
        assertEquals(answer(1, "Gast neu", 2_000, SyncStatus.PENDING, owner = user), dao.get(user, 1))
        assertEquals(newerOwn, dao.get(user, 2))
        assertEquals(equalOwn, dao.get(user, 3))
        assertTrue(dao.getGuestAnswers().isEmpty())
    }

    @Test
    fun `adoptGuestAnswers leaves other accounts alone`() = runTest {
        // Given
        val other = answer(1, "Anderes Konto", 1, SyncStatus.PENDING, owner = "user-2")
        dao.upsert(other)
        dao.upsert(answer(1, "Gast", 2, SyncStatus.PENDING, owner = guest))

        // When
        dao.adoptGuestAnswers(user)

        // Then
        assertEquals(other, dao.get("user-2", 1))
        assertEquals("Gast", dao.get(user, 1)?.text)
    }

    @Test
    fun `deleteGuestAnswers removes only guest answers`() = runTest {
        // Given
        val own = answer(1, "Konto", 1, SyncStatus.SYNCED, owner = user)
        dao.upsert(own)
        dao.upsert(answer(1, "Gast", 1, SyncStatus.PENDING, owner = guest))

        // When
        dao.deleteGuestAnswers()

        // Then
        assertTrue(dao.getGuestAnswers().isEmpty())
        assertEquals(own, dao.get(user, 1))
    }
}
