package com.pisa.app.feature.question.domain.entity

/**
 * Who can see the user's answer. The author chooses [PRIVATE] or asks for publication ([IN_REVIEW]);
 * only a reviewer sets [PUBLISHED] or [REJECTED] (with a reason). The backend enforces the same rules.
 */
enum class AnswerStatus {
    /** Only the author sees it. */
    PRIVATE,

    /** The author asked for publication; a reviewer still has to decide. */
    IN_REVIEW,

    /** A reviewer declined publication, see [Answer.rejectionReason]. Only the author sees it. */
    REJECTED,

    /** Visible to all users under the author's display name. */
    PUBLISHED,
    ;

    /** The author wants it public (whether or not it has been reviewed yet). */
    val isSubmitted: Boolean get() = this != PRIVATE

    companion object {
        /**
         * The status after the author saves [newText] with the "publish" choice [publish], starting from
         * [current] (`null` for a new answer). Unchanged text keeps a review result; changed text or a new
         * request goes (back) to review.
         */
        fun afterAuthorSave(current: Answer?, newText: String, publish: Boolean): AnswerStatus = when {
            !publish -> PRIVATE
            current != null && current.status.isSubmitted && current.text == newText -> current.status
            else -> IN_REVIEW
        }
    }
}
