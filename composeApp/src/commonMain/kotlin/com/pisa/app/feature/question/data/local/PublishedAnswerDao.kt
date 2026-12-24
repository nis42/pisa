package com.pisa.app.feature.question.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import com.pisa.app.feature.question.domain.entity.ReportReason
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PublishedAnswerDao {

    /** Other users' published answers to the question, newest first. */
    @Query("SELECT * FROM published_answer WHERE questionNumber = :questionNumber ORDER BY updatedAtMillis DESC")
    abstract fun observe(questionNumber: Int): Flow<List<PublishedAnswerDto>>

    @Query("DELETE FROM published_answer WHERE questionNumber = :questionNumber")
    abstract suspend fun deleteForQuestion(questionNumber: Int)

    /**
     * Marks a cached answer as reported by the user, right after the report was sent (the next pull brings the
     * same from the backend). A first report stays: reporting again doesn't change it, like in the backend.
     */
    @Query(
        """
        UPDATE published_answer SET myReportReason = :reason, myReportComment = :comment
        WHERE questionNumber = :questionNumber AND authorId = :authorId AND myReportReason IS NULL
        """,
    )
    abstract suspend fun markReported(questionNumber: Int, authorId: String, reason: ReportReason, comment: String?)

    @Insert
    abstract suspend fun insert(answers: List<PublishedAnswerDto>)

    /** Replaces everything cached for the question with [answers], so withdrawn answers disappear. */
    @Transaction
    open suspend fun replaceForQuestion(questionNumber: Int, answers: List<PublishedAnswerDto>) {
        deleteForQuestion(questionNumber)
        insert(answers)
    }
}
