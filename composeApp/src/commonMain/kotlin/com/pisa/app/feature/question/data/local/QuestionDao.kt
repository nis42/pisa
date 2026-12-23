package com.pisa.app.feature.question.data.local

import androidx.paging.PagingSource
import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import kotlinx.coroutines.flow.Flow

@Dao
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
abstract class QuestionDao {

    @Query("SELECT * FROM question ORDER BY number")
    abstract fun observeAll(): Flow<List<QuestionDto>>

    /**
     * Pages over the questions whose number or [QuestionDto.searchText] contains [pattern], ordered by
     * number; an empty [pattern] matches all. [pattern] must come from [toSearchPattern] (case-folded,
     * wildcards escaped with [LIKE_ESCAPE]). Room invalidates the source whenever the table changes.
     */
    @Query(
        """
        SELECT * FROM question
        WHERE CAST(number AS TEXT) LIKE '%' || :pattern || '%' ESCAPE '\'
           OR searchText LIKE '%' || :pattern || '%' ESCAPE '\'
        ORDER BY number
        """,
    )
    abstract fun pagingSource(pattern: String): PagingSource<Int, QuestionDto>

    @Query("SELECT * FROM question WHERE number = :number")
    abstract fun observe(number: Int): Flow<QuestionDto?>

    @Upsert
    abstract suspend fun upsert(questions: List<QuestionDto>)

    @Query("DELETE FROM question WHERE number = :number")
    abstract suspend fun delete(number: Int)

    @Query("DELETE FROM question WHERE number NOT IN (:numbers)")
    abstract suspend fun deleteAllExcept(numbers: List<Int>)

    @Query("DELETE FROM question WHERE number IN (:numbers)")
    abstract suspend fun deleteAll(numbers: List<Int>)

    @Query("SELECT version FROM question_catalog WHERE id = ${QuestionCatalogDto.SINGLETON_ID}")
    abstract suspend fun getCatalogVersion(): Int?

    @Query("SELECT remoteCursor FROM question_catalog WHERE id = ${QuestionCatalogDto.SINGLETON_ID}")
    abstract suspend fun getRemoteCursor(): String?

    @Query("UPDATE question_catalog SET remoteCursor = :cursor WHERE id = ${QuestionCatalogDto.SINGLETON_ID}")
    abstract suspend fun setRemoteCursor(cursor: String)

    /**
     * Applies questions pulled from the backend and remembers [cursor] as the position to continue
     * from, atomically: a crash never records a cursor for changes that were not applied.
     */
    @Transaction
    open suspend fun applyRemoteChanges(upserts: List<QuestionDto>, deletedNumbers: List<Int>, cursor: String) {
        upsert(upserts)
        deleteAll(deletedNumbers)
        setRemoteCursor(cursor)
    }

    @Upsert
    abstract suspend fun upsertCatalog(catalog: QuestionCatalogDto)

    /**
     * Makes [questions] the complete question set and records [version], atomically. Questions are
     * updated in place rather than deleted and re-inserted, so rows referencing them survive.
     */
    @Transaction
    open suspend fun replaceCatalog(version: Int, questions: List<QuestionDto>) {
        deleteAllExcept(questions.map { it.number })
        upsert(questions)
        upsertCatalog(QuestionCatalogDto(version = version))
    }
}
