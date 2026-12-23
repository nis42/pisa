package com.pisa.app.feature.question.presentation

import androidx.compose.runtime.Immutable
import com.pisa.app.feature.question.domain.entity.PublishedAnswer

/** Another user's published answer as shown in the list below the own answer. [text] is Markdown. */
@Immutable
data class PublishedAnswerUiModel(
    val authorId: String,
    val authorName: String,
    val text: String,
)

fun PublishedAnswer.toUiModel(): PublishedAnswerUiModel =
    PublishedAnswerUiModel(authorId = authorId, authorName = authorName, text = text)
