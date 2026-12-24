package com.pisa.app.feature.question.presentation

/**
 * Immutable display model of a single question. [publishedAnswerCount] is how many answers others can read
 * (shown in the question list; 0 where unknown).
 */
data class QuestionUiModel(
    val number: Int,
    val text: String,
    val points: Int,
    val publishedAnswerCount: Int = 0,
)
