package com.pisa.app.feature.quiz.domain.entity

import com.pisa.app.feature.question.domain.entity.Question

/** One card of a quiz: the [question] on the front, the user's stored [answer] (Markdown) on the back. */
data class QuizCard(
    val question: Question,
    val answer: String?,
)
