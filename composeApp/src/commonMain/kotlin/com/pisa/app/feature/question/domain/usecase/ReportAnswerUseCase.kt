package com.pisa.app.feature.question.domain.usecase

import com.pisa.app.feature.question.domain.entity.REPORT_COMMENT_MAX_LENGTH
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.feature.question.domain.repository.AnswerRepository

/**
 * Reports another user's published answer to the question; it is hidden from the reporting user right away.
 * The comment is optional and cut to [REPORT_COMMENT_MAX_LENGTH] characters.
 */
class ReportAnswerUseCase(private val repository: AnswerRepository) {
    suspend operator fun invoke(questionNumber: Int, authorId: String, reason: ReportReason, comment: String): Result<Unit> =
        repository.reportAnswer(questionNumber, authorId, reason, comment.trim().take(REPORT_COMMENT_MAX_LENGTH))
}
