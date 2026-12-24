package com.pisa.app.feature.question.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PublishedAnswerDao {

    /** Other users' published answers to the question, newest first. */
    @Query("SELECT * FROM published_answer WHERE questionNumber = :questionNumber ORDER BY updatedAtMillis DESC")
    abstract fun observe(questionNumber: Int): Flow<List<PublishedAnswerDto>>

    @Query("DELETE FROM published_answer WHERE questionNumber = :questionNumber")
    abstract suspend fun deleteForQuestion(questionNumber: Int)

    /** Removes one cached answer, e.g. right after the user reported it. */
    @Query("DELETE FROM published_answer WHERE questionNumber = :questionNumber AND authorId = :authorId")
    abstract suspend fun delete(questionNumber: Int, authorId: String)

    @Insert
    abstract suspend fun insert(answers: List<PublishedAnswerDto>)

    /** Replaces everything cached for the question with [answers], so withdrawn answers disappear. */
    @Transaction
    open suspend fun replaceForQuestion(questionNumber: Int, answers: List<PublishedAnswerDto>) {
        deleteForQuestion(questionNumber)
        insert(answers)
    }
}
