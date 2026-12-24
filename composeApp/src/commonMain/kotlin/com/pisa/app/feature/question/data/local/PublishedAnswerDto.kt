package com.pisa.app.feature.question.data.local

import androidx.room3.Entity
import com.pisa.app.feature.question.domain.entity.ReportReason

/**
 * Room row caching another user's published answer to the question with [questionNumber]. Pull-only:
 * the rows of a question are replaced as a whole on every pull, so withdrawn answers disappear.
 * [myReportReason] / [myReportComment]: the signed-in user reported this answer (shown as a mark).
 */
@Entity(tableName = "published_answer", primaryKeys = ["questionNumber", "authorId"])
data class PublishedAnswerDto(
    val questionNumber: Int,
    val authorId: String,
    val authorName: String,
    val text: String,
    val updatedAtMillis: Long,
    val myReportReason: ReportReason? = null,
    val myReportComment: String? = null,
)
