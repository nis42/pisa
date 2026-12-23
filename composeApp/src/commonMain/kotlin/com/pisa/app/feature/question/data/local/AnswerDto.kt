package com.pisa.app.feature.question.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.domain.entity.AnswerStatus

/**
 * Room row for the user's answer to the question with [questionNumber] (one answer per question).
 *
 * Deliberately no foreign key to `question`: a catalog update removing a question must not delete an
 * answer that may not be synced yet. [updatedAtMillis] decides conflicts (last write wins).
 * [status] is synced like the text (stored by name); [rejectionReason] and [publishedText] (the version others
 * see while a revision is reviewed) only ever come from the backend.
 */
@Entity(tableName = "answer")
data class AnswerDto(
    @PrimaryKey val questionNumber: Int,
    val text: String,
    val updatedAtMillis: Long,
    val syncStatus: SyncStatus,
    @ColumnInfo(defaultValue = "PRIVATE") val status: AnswerStatus = AnswerStatus.PRIVATE,
    val rejectionReason: String? = null,
    val publishedText: String? = null,
)
