package com.pisa.app.feature.question.data.local

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.database.AppDatabase
import com.pisa.app.feature.question.domain.entity.ReportReason
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Runs the real Room DAO SQL against an in-memory SQLite database (JVM only). */
class PublishedAnswerDaoTest {

    private val database = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val dao = database.publishedAnswerDao()

    @AfterTest
    fun tearDown() {
        database.close()
    }

    private fun answer(questionNumber: Int, authorId: String, updatedAtMillis: Long) = PublishedAnswerDto(
        questionNumber = questionNumber,
        authorId = authorId,
        authorName = "Name $authorId",
        text = "Antwort von $authorId",
        updatedAtMillis = updatedAtMillis,
    )

    @Test
    fun `observe is empty when nothing was pulled`() = runTest {
        assertTrue(dao.observe(1).first().isEmpty())
    }

    @Test
    fun `observe returns the answers of the question newest first`() = runTest {
        // Given
        val older = answer(1, "user-2", updatedAtMillis = 1_000)
        val newer = answer(1, "user-3", updatedAtMillis = 2_000)
        dao.replaceForQuestion(1, listOf(older, newer))

        // When / Then
        assertEquals(listOf(newer, older), dao.observe(1).first())
    }

    @Test
    fun `replaceForQuestion replaces the answers of that question only`() = runTest {
        // Given
        val otherQuestion = answer(2, "user-2", updatedAtMillis = 1_000)
        dao.replaceForQuestion(1, listOf(answer(1, "user-2", 1_000), answer(1, "user-3", 2_000)))
        dao.replaceForQuestion(2, listOf(otherQuestion))

        // When: user-3 withdrew their answer to question 1
        val remaining = answer(1, "user-2", updatedAtMillis = 3_000)
        dao.replaceForQuestion(1, listOf(remaining))

        // Then
        assertEquals(listOf(remaining), dao.observe(1).first())
        assertEquals(listOf(otherQuestion), dao.observe(2).first())
    }

    @Test
    fun `a pulled answer stores the users own report`() = runTest {
        // Given
        val reported = answer(1, "user-2", 1_000).copy(myReportReason = ReportReason.SPAM, myReportComment = "Werbung")

        // When
        dao.replaceForQuestion(1, listOf(reported))

        // Then
        assertEquals(listOf(reported), dao.observe(1).first())
    }

    @Test
    fun `markReported marks only that authors answer to that question`() = runTest {
        // Given
        val sameAuthorOtherQuestion = answer(2, "user-2", updatedAtMillis = 1_000)
        val otherAuthor = answer(1, "user-3", updatedAtMillis = 2_000)
        dao.replaceForQuestion(1, listOf(answer(1, "user-2", 1_000), otherAuthor))
        dao.replaceForQuestion(2, listOf(sameAuthorOtherQuestion))

        // When
        dao.markReported(questionNumber = 1, authorId = "user-2", reason = ReportReason.WRONG_OR_DANGEROUS, comment = "Giftig")

        // Then: the answer stays, marked
        assertEquals(
            listOf(
                otherAuthor,
                answer(1, "user-2", 1_000).copy(myReportReason = ReportReason.WRONG_OR_DANGEROUS, myReportComment = "Giftig"),
            ),
            dao.observe(1).first(),
        )
        assertEquals(listOf(sameAuthorOtherQuestion), dao.observe(2).first())
    }

    @Test
    fun `markReported keeps the first report`() = runTest {
        // Given
        dao.replaceForQuestion(1, listOf(answer(1, "user-2", 1_000)))
        dao.markReported(1, "user-2", ReportReason.SPAM, comment = "Werbung")

        // When
        dao.markReported(1, "user-2", ReportReason.OTHER, comment = null)

        // Then
        val stored = dao.observe(1).first().single()
        assertEquals(ReportReason.SPAM, stored.myReportReason)
        assertEquals("Werbung", stored.myReportComment)
    }

    @Test
    fun `markReported without a comment stores none`() = runTest {
        // Given
        dao.replaceForQuestion(1, listOf(answer(1, "user-2", 1_000)))

        // When
        dao.markReported(1, "user-2", ReportReason.OTHER, comment = null)

        // Then
        val stored = dao.observe(1).first().single()
        assertEquals(ReportReason.OTHER, stored.myReportReason)
        assertEquals(null, stored.myReportComment)
    }

    @Test
    fun `replaceForQuestion with no answers clears the question`() = runTest {
        // Given
        dao.replaceForQuestion(1, listOf(answer(1, "user-2", 1_000)))

        // When
        dao.replaceForQuestion(1, emptyList())

        // Then
        assertTrue(dao.observe(1).first().isEmpty())
    }
}
