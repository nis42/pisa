package com.pisa.app.feature.question.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PublishedAnswerCountDao {

    @Query("SELECT * FROM published_answer_count")
    abstract fun observeAll(): Flow<List<PublishedAnswerCountDto>>

    @Query("DELETE FROM published_answer_count")
    abstract suspend fun deleteAll()

    @Insert
    abstract suspend fun insert(counts: List<PublishedAnswerCountDto>)

    /** Replaces all counts, so questions whose answers were all withdrawn drop to zero. */
    @Transaction
    open suspend fun replaceAll(counts: List<PublishedAnswerCountDto>) {
        deleteAll()
        insert(counts)
    }
}
