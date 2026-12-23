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

/** Runs the real Room DAO SQL against an in-memory SQLite database (JVM only). */
class AnswerDaoTest {

    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val dao = database.answerDao()

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `observe is null when no answer was stored`() = runTest {
        assertNull(dao.observe(1).first())
    }

    @Test
    fun `upsert stores the answer including its sync status`() = runTest {
        // Given
        val answer = AnswerDto(questionNumber = 1, text = "Antwort", updatedAtMillis = 42, syncStatus = SyncStatus.PENDING)

        // When
        dao.upsert(answer)

        // Then
        assertEquals(answer, dao.observe(1).first())
    }

    @Test
    fun `upsert replaces the answer to the same question`() = runTest {
        // Given
        dao.upsert(AnswerDto(questionNumber = 1, text = "Alt", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED))
        val updated = AnswerDto(questionNumber = 1, text = "Neu", updatedAtMillis = 2, syncStatus = SyncStatus.PENDING)

        // When
        dao.upsert(updated)

        // Then
        assertEquals(updated, dao.observe(1).first())
    }

    @Test
    fun `answers survive a catalog update that removes their question`() = runTest {
        // Given
        val questions = database.questionDao()
        questions.replaceCatalog(version = 1, questions = listOf(QuestionDto(number = 1, text = "Frage", points = 1)))
        val answer = AnswerDto(questionNumber = 1, text = "Antwort", updatedAtMillis = 1, syncStatus = SyncStatus.PENDING)
        dao.upsert(answer)

        // When
        questions.replaceCatalog(version = 2, questions = listOf(QuestionDto(number = 2, text = "Andere", points = 1)))

        // Then
        assertEquals(answer, dao.observe(1).first())
    }

    @Test
    fun `observeAll returns the stored answers to the given questions only`() = runTest {
        // Given
        val first = AnswerDto(questionNumber = 1, text = "Eins", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED)
        val third = AnswerDto(questionNumber = 3, text = "Drei", updatedAtMillis = 3, syncStatus = SyncStatus.PENDING)
        dao.upsert(first)
        dao.upsert(AnswerDto(questionNumber = 2, text = "Zwei", updatedAtMillis = 2, syncStatus = SyncStatus.SYNCED))
        dao.upsert(third)

        // When
        val answers = dao.observeAll(listOf(1, 3, 4)).first()

        // Then
        assertEquals(setOf(first, third), answers.toSet())
    }

    @Test
    fun `a stored answer is private by default`() = runTest {
        // When
        dao.upsert(AnswerDto(1, "Antwort", updatedAtMillis = 1, syncStatus = SyncStatus.SYNCED))

        // Then
        assertEquals(AnswerStatus.PRIVATE, dao.get(1)?.status)
        assertNull(dao.get(1)?.rejectionReason)
    }

    @Test
    fun `upsert stores the status and the rejection reason`() = runTest {
        // Given
        val answer = AnswerDto(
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
        assertEquals(answer, dao.get(1))
    }

    @Test
    fun `markSynced marks the pushed version as synced`() = runTest {
        // Given
        dao.upsert(AnswerDto(1, "Antwort", 5, SyncStatus.PENDING, status = AnswerStatus.IN_REVIEW))

        // When
        dao.markSynced(questionNumber = 1, text = "Antwort", updatedAtMillis = 5, status = AnswerStatus.IN_REVIEW)

        // Then
        assertEquals(SyncStatus.SYNCED, dao.get(1)?.syncStatus)
    }

    @Test
    fun `markSynced keeps the answer pending when its status changed since the push`() = runTest {
        // Given: pushed as private, then submitted in the same millisecond
        dao.upsert(AnswerDto(1, "Antwort", 5, SyncStatus.PENDING, status = AnswerStatus.IN_REVIEW))

        // When
        dao.markSynced(questionNumber = 1, text = "Antwort", updatedAtMillis = 5, status = AnswerStatus.PRIVATE)

        // Then
        assertEquals(SyncStatus.PENDING, dao.get(1)?.syncStatus)
    }

    @Test
    fun `upsertSyncedIfNotPending stores the pulled review result`() = runTest {
        // Given: submitted and synced
        dao.upsert(AnswerDto(1, "Antwort", 1, SyncStatus.SYNCED, status = AnswerStatus.IN_REVIEW))

        // When: a reviewer rejected it
        dao.upsertSyncedIfNotPending(
            listOf(
                AnswerDto(1, "Antwort", 2, SyncStatus.SYNCED, status = AnswerStatus.REJECTED, rejectionReason = "Falsch"),
            ),
        )

        // Then
        assertEquals(AnswerStatus.REJECTED, dao.get(1)?.status)
        assertEquals("Falsch", dao.get(1)?.rejectionReason)
    }
}
