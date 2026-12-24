package com.pisa.app.feature.moderation.data.mapper

import com.pisa.app.feature.moderation.data.remote.ModerationItemRemoteDto
import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.ReportReason

/** Unknown values from a newer backend: the status counts as private, unknown report reasons are left out. */
fun ModerationItemRemoteDto.toEntity(): ModerationItem = ModerationItem(
    authorId = authorId,
    authorName = authorName,
    questionNumber = questionNumber,
    text = text,
    status = when (status) {
        "in_review" -> AnswerStatus.IN_REVIEW
        "rejected" -> AnswerStatus.REJECTED
        "published" -> AnswerStatus.PUBLISHED
        else -> AnswerStatus.PRIVATE
    },
    publishedText = publishedText,
    isHiddenByReports = reportedHidden,
    reportCount = reportCount,
    reportReasons = reportReasons.mapNotNull { reason ->
        when (reason) {
            "inappropriate" -> ReportReason.INAPPROPRIATE
            "wrong_or_dangerous" -> ReportReason.WRONG_OR_DANGEROUS
            "spam" -> ReportReason.SPAM
            "other" -> ReportReason.OTHER
            else -> null
        }
    },
    reportComments = reportComments,
    // Passed back unchanged, so the backend can tell whether the moderator saw the current version.
    version = updatedAt,
)
