package com.pisa.app.feature.question.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AnswerDao {

    @Query("SELECT * FROM answer WHERE questionNumber = :questionNumber")
    fun observe(questionNumber: Int): Flow<AnswerDto?>

    @Upsert
    suspend fun upsert(answer: AnswerDto)
}
