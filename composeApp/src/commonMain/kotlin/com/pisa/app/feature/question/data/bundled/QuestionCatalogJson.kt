package com.pisa.app.feature.question.data.bundled

import kotlinx.serialization.Serializable

/**
 * Format of the bundled `files/questions.json`. Bump [version] whenever the questions change,
 * so installed apps re-import them.
 */
@Serializable
data class QuestionCatalogJson(
    val version: Int,
    val questions: List<QuestionJson>,
)

@Serializable
data class QuestionJson(
    val number: Int,
    val text: String,
    val points: Int,
)
