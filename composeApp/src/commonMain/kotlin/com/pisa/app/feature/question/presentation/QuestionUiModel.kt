package com.pisa.app.feature.question.presentation

/** Immutable display model of a single question. */
data class QuestionUiModel(
    val number: Int,
    val text: String,
    val points: Int,
)
