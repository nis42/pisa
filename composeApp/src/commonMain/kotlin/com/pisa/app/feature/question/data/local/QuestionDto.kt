package com.pisa.app.feature.question.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** Room row for a question; the question [number] is unique and serves as primary key. */
@Entity(tableName = "question")
data class QuestionDto(
    @PrimaryKey val number: Int,
    val text: String,
    val points: Int,
)
