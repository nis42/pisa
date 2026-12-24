package com.pisa.app.feature.question.domain.entity

import kotlin.time.Instant

/**
 * Another user's answer they chose to publish. [text] is Markdown; [authorName] their display name.
 * [myReport] is set if the signed-in user reported it (until moderators resolve the reports).
 */
data class PublishedAnswer(
    val questionNumber: Int,
    val authorId: String,
    val authorName: String,
    val text: String,
    val updatedAt: Instant,
    val myReport: MyReport? = null,
)

/** The signed-in user's report of an answer. */
data class MyReport(
    val reason: ReportReason,
    val comment: String?,
)
