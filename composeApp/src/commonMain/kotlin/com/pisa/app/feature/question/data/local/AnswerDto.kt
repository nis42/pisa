package com.pisa.app.feature.question.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.question.domain.entity.AnswerStatus

/**
 * Room row for the answer of the account [ownerId] to the question with [questionNumber] (one answer per
 * account and question). Answers written while signed out belong to [GUEST_OWNER] until an account adopts
 * them; the answers of other accounts on the same device stay stored but are never shown or synced.
 *
 * Deliberately no foreign key to `question`: a catalog update removing a question must not delete an
 * answer that may not be synced yet. [updatedAtMillis] decides conflicts (last write wins).
 * [status] is synced like the text (stored by name); [rejectionReason] and [publishedText] (the version others
 * see while a revision is reviewed) only ever come from the backend.
 */
@Entity(tableName = "answer", primaryKeys = ["ownerId", "questionNumber"])
data class AnswerDto(
    val questionNumber: Int,
    val text: String,
    val updatedAtMillis: Long,
    val syncStatus: SyncStatus,
    @ColumnInfo(defaultValue = "PRIVATE") val status: AnswerStatus = AnswerStatus.PRIVATE,
    val rejectionReason: String? = null,
    val publishedText: String? = null,
    @ColumnInfo(defaultValue = "") val ownerId: String = GUEST_OWNER,
) {
    companion object {
        /** Owner of answers written while signed out. */
        const val GUEST_OWNER: String = ""
    }
}
