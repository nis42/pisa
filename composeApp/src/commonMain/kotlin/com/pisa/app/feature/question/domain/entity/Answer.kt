package com.pisa.app.feature.question.domain.entity

import kotlin.time.Instant

/**
 * The user's answer to the question with [questionNumber]. [text] is stored as entered (later
 * Markdown). [isSynced] is false while the latest change has not reached the backend yet.
 */
data class Answer(
    val questionNumber: Int,
    val text: String,
    val updatedAt: Instant,
    val isSynced: Boolean,
)
