package com.pisa.app.feature.question.domain.entity

/** A question with its [number], question [text] and the [points] it is worth. */
data class Question(
    val number: Int,
    val text: String,
    val points: Int,
)
