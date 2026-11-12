package com.pisa.app.feature.question.domain.entity

/** A value class representing a search query for questions. */
@kotlin.jvm.JvmInline
value class QuestionSearchQuery(val value: String = "") {
    val trimmed: String get() = value.trim()
    val isBlank: Boolean get() = value.isBlank()
}
