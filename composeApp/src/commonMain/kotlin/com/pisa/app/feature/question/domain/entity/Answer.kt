package com.pisa.app.feature.question.domain.entity

import kotlin.time.Instant

/**
 * The user's answer to the question with [questionNumber]. [text] is stored as entered (Markdown).
 * [isSynced] is false while the latest change has not reached the backend yet.
 * [status]: who can see it; [rejectionReason] is the reviewer's explanation while [AnswerStatus.REJECTED].
 * [publishedText] is the approved version others currently see, if any: it stays online while a revision
 * is in review or was rejected, and goes offline when the answer is made private.
 */
data class Answer(
    val questionNumber: Int,
    val text: String,
    val updatedAt: Instant,
    val isSynced: Boolean,
    val status: AnswerStatus = AnswerStatus.PRIVATE,
    val rejectionReason: String? = null,
    val publishedText: String? = null,
) {
    /** An older, approved version is online while [text] is reviewed or was rejected. */
    val hasOlderPublishedVersion: Boolean get() = publishedText != null && status != AnswerStatus.PUBLISHED
}
