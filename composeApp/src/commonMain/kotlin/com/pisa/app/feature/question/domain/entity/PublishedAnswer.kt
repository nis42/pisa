package com.pisa.app.feature.question.domain.entity

import kotlin.time.Instant

/** Another user's answer they chose to publish. [text] is Markdown; [authorName] their display name. */
data class PublishedAnswer(
    val questionNumber: Int,
    val authorId: String,
    val authorName: String,
    val text: String,
    val updatedAt: Instant,
)
