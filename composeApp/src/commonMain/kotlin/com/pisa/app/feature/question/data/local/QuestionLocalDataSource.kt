package com.pisa.app.feature.question.data.local

import androidx.paging.PagingSource
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single

/** Local (Room) access for questions — the single source of truth the UI observes. */
interface QuestionLocalDataSource {
    fun observeQuestions(): Flow<List<QuestionDto>>

    fun observeQuestion(number: Int): Flow<QuestionDto?>

    /** A new paging source over all questions, ordered by number. */
    fun questionsPagingSource(): PagingSource<Int, QuestionDto>

    /** Version of the imported question catalog, or `null` if none was imported yet. */
    suspend fun getCatalogVersion(): Int?

    /** Replaces all questions with [questions] and records [version]. */
    suspend fun replaceCatalog(version: Int, questions: List<QuestionDto>)
}

@Single
class RoomQuestionLocalDataSource(
    private val dao: QuestionDao,
) : QuestionLocalDataSource {
    override fun observeQuestions(): Flow<List<QuestionDto>> = dao.observeAll()
    override fun observeQuestion(number: Int): Flow<QuestionDto?> = dao.observe(number)
    override fun questionsPagingSource(): PagingSource<Int, QuestionDto> = dao.pagingSource()
    override suspend fun getCatalogVersion(): Int? = dao.getCatalogVersion()
    override suspend fun replaceCatalog(version: Int, questions: List<QuestionDto>) =
        dao.replaceCatalog(version, questions)
}
