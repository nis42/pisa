package com.pisa.app.feature.question.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AnswerDao {

    @Query("SELECT * FROM answer WHERE questionNumber = :questionNumber")
    fun observe(questionNumber: Int): Flow<AnswerDto?>

    /** The stored answers to [questionNumbers]; numbers without an answer have no row. */
    @Query("SELECT * FROM answer WHERE questionNumber IN (:questionNumbers)")
    fun observeAll(questionNumbers: List<Int>): Flow<List<AnswerDto>>

    @Upsert
    suspend fun upsert(answer: AnswerDto)
}
