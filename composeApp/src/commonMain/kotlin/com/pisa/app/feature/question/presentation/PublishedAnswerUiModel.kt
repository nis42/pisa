package com.pisa.app.feature.question.presentation

import androidx.compose.runtime.Immutable
import com.pisa.app.feature.question.domain.entity.PublishedAnswer
import com.pisa.app.feature.question.domain.entity.ReportReason

/**
 * Another user's published answer as shown in the list below the own answer. [text] is Markdown.
 * [myReportReason] / [myReportComment]: the user reported it; the answer is marked instead of offering the menu.
 */
@Immutable
data class PublishedAnswerUiModel(
    val authorId: String,
    val authorName: String,
    val text: String,
    val myReportReason: ReportReason? = null,
    val myReportComment: String? = null,
) {
    val isReportedByMe: Boolean get() = myReportReason != null
}

fun PublishedAnswer.toUiModel(): PublishedAnswerUiModel = PublishedAnswerUiModel(
    authorId = authorId,
    authorName = authorName,
    text = text,
    myReportReason = myReport?.reason,
    myReportComment = myReport?.comment,
)
