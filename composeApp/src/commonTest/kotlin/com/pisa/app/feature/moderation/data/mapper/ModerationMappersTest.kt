package com.pisa.app.feature.moderation.data.mapper

import com.pisa.app.feature.moderation.data.remote.ModerationItemRemoteDto
import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.ReportReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModerationMappersTest {

    private val dto = ModerationItemRemoteDto(
        authorId = "user-2",
        authorName = "Pilzfreund",
        questionNumber = 3,
        text = "Neu",
        status = "in_review",
        publishedText = "Alt",
        reportedHidden = true,
        reportCount = 2,
        reportReasons = listOf("inappropriate", "wrong_or_dangerous", "spam", "other"),
        reportComments = listOf("Werbung"),
        updatedAt = "2026-12-24T10:00:00.123456+00:00",
    )

    @Test
    fun `maps all fields and keeps the version unchanged`() {
        assertEquals(
            ModerationItem(
                authorId = "user-2",
                authorName = "Pilzfreund",
                questionNumber = 3,
                text = "Neu",
                status = AnswerStatus.IN_REVIEW,
                publishedText = "Alt",
                isHiddenByReports = true,
                reportCount = 2,
                reportReasons = listOf(
                    ReportReason.INAPPROPRIATE,
                    ReportReason.WRONG_OR_DANGEROUS,
                    ReportReason.SPAM,
                    ReportReason.OTHER,
                ),
                reportComments = listOf("Werbung"),
                version = "2026-12-24T10:00:00.123456+00:00",
            ),
            dto.toEntity(),
        )
    }

    @Test
    fun `maps every status and treats unknown ones as private`() {
        assertEquals(AnswerStatus.IN_REVIEW, dto.copy(status = "in_review").toEntity().status)
        assertEquals(AnswerStatus.REJECTED, dto.copy(status = "rejected").toEntity().status)
        assertEquals(AnswerStatus.PUBLISHED, dto.copy(status = "published").toEntity().status)
        assertEquals(AnswerStatus.PRIVATE, dto.copy(status = "private").toEntity().status)
        assertEquals(AnswerStatus.PRIVATE, dto.copy(status = "archived").toEntity().status)
    }

    @Test
    fun `leaves out unknown report reasons`() {
        val item = dto.copy(reportReasons = listOf("spam", "harassment")).toEntity()

        assertEquals(listOf(ReportReason.SPAM), item.reportReasons)
    }

    @Test
    fun `an item is reported when it has reports`() {
        assertTrue(dto.toEntity().isReported)
        assertFalse(dto.copy(reportCount = 0).toEntity().isReported)
    }
}
