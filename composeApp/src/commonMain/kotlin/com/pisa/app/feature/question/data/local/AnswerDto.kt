package com.pisa.app.feature.question.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.pisa.app.core.sync.SyncStatus

/**
 * Room row for the user's answer to the question with [questionNumber] (one answer per question).
 *
 * Deliberately no foreign key to `question`: a catalog update removing a question must not delete an
 * answer that may not be synced yet. [updatedAtMillis] decides conflicts (last write wins).
 */
@Entity(tableName = "answer")
data class AnswerDto(
    @PrimaryKey val questionNumber: Int,
    val text: String,
    val updatedAtMillis: Long,
    val syncStatus: SyncStatus,
)
