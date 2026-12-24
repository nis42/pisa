package com.pisa.app.feature.moderation.fake

import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.question.domain.entity.AnswerStatus

/** A [ModerationItem] for tests: an answer in review without reports unless overridden. */
fun moderationItem(
    authorId: String = "user-2",
    questionNumber: Int = 3,
    text: String = "Antwort",
    status: AnswerStatus = AnswerStatus.IN_REVIEW,
    reportCount: Int = 0,
    version: String = "2026-12-24T10:00:00.123456+00:00",
) = ModerationItem(
    authorId = authorId,
    authorName = "Name $authorId",
    questionNumber = questionNumber,
    text = text,
    status = status,
    publishedText = null,
    isHiddenByReports = false,
    reportCount = reportCount,
    reportReasons = emptyList(),
    reportComments = emptyList(),
    version = version,
)
