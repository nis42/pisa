package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.entity.REPORT_COMMENT_MAX_LENGTH
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportAnswerUseCaseTest {

    private val repository = FakeAnswerRepository()
    private val reportAnswer = ReportAnswerUseCase(repository)

    @Test
    fun `reports the answer with the trimmed comment`() = runTest {
        // When
        val result = reportAnswer(questionNumber = 3, authorId = "user-2", reason = ReportReason.SPAM, comment = "  Werbung ")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(Triple(3, "user-2", ReportReason.SPAM)), repository.reports)
        assertEquals(listOf<String?>("Werbung"), repository.reportComments)
    }

    @Test
    fun `cuts the comment to the maximum length`() = runTest {
        // When
        reportAnswer(3, "user-2", ReportReason.OTHER, comment = "x".repeat(REPORT_COMMENT_MAX_LENGTH + 20))

        // Then
        assertEquals(REPORT_COMMENT_MAX_LENGTH, repository.reportComments.single()?.length)
    }

    @Test
    fun `returns the failure of the repository`() = runTest {
        // Given
        repository.reportResult = Result.failure(IllegalStateException("offline"))

        // When / Then
        assertTrue(reportAnswer(3, "user-2", ReportReason.INAPPROPRIATE, comment = "").isFailure)
    }
}
