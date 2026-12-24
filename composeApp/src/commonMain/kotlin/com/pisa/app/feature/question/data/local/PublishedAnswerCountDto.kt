package com.pisa.app.feature.question.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * How many published answers the question with [questionNumber] has, as last pulled. Pull-only and replaced
 * as a whole; questions without published answers have no row.
 */
@Entity(tableName = "published_answer_count")
data class PublishedAnswerCountDto(
    @PrimaryKey val questionNumber: Int,
    val count: Int,
)
