package com.pisa.app.feature.moderation.domain.entity

import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.ReportReason

/**
 * An answer a moderator has to look at: waiting for review ([status] = in review) and/or reported.
 *
 * [text] is the version to decide on, [publishedText] what others see right now (if anything; it differs from
 * [text] for a revision of a published answer). [isHiddenByReports]: taken offline automatically by reports.
 * [version] identifies the exact version shown, so a decision never applies to a newer one the moderator
 * hasn't seen.
 */
data class ModerationItem(
    val authorId: String,
    val authorName: String?,
    val questionNumber: Int,
    val text: String,
    val status: AnswerStatus,
    val publishedText: String?,
    val isHiddenByReports: Boolean,
    val reportCount: Int,
    val reportReasons: List<ReportReason>,
    val reportComments: List<String>,
    val version: String,
) {
    val isReported: Boolean get() = reportCount > 0
}

/** The author changed the answer after the moderator loaded it; reload and decide again. */
class AnswerChangedException : IllegalStateException("the answer changed in the meantime")

/** The signed-in user is not (or no longer) a moderator or admin. */
class NotAModeratorException : IllegalStateException("moderation needs the moderator or admin role")

/** A rejection needs a reason, which the author gets to see. */
class RejectionReasonRequiredException : IllegalArgumentException("a rejection needs a reason")
