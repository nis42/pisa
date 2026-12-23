package com.pisa.app.feature.question.fake

import androidx.paging.PagingSource
import androidx.paging.testing.asPagingSourceFactory
import com.pisa.app.feature.question.data.local.QuestionDto
import com.pisa.app.feature.question.data.local.QuestionLocalDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeQuestionLocalDataSource(
    initial: List<QuestionDto> = emptyList(),
    var catalogVersion: Int? = null,
) : QuestionLocalDataSource {
    val questions = MutableStateFlow(initial)
    var replaceCalls: Int = 0
        private set

    /** Queries passed to [questionsPagingSource], in call order. */
    val pagingQueries: MutableList<String> = mutableListOf()

    // Mirrors the DAO's `ORDER BY number`.
    override fun observeQuestions(): Flow<List<QuestionDto>> =
        questions.map { dtos -> dtos.sortedBy { it.number } }

    override fun observeQuestion(number: Int): Flow<QuestionDto?> =
        questions.map { dtos -> dtos.firstOrNull { it.number == number } }

    // Mirrors the DAO search: trimmed, case-folded like `searchText`, matched literally (wildcards
    // are escaped) against the number or `searchText`; a blank query matches everything.
    override fun questionsPagingSource(query: String): PagingSource<Int, QuestionDto> {
        pagingQueries += query
        val folded = query.trim().lowercase()
        return questions.value
            .filter { it.number.toString().contains(folded) || it.searchText.contains(folded) }
            .sortedBy { it.number }
            .asPagingSourceFactory()
            .invoke()
    }

    override suspend fun getCatalogVersion(): Int? = catalogVersion

    /** Mirrors `question_catalog.remoteCursor`. */
    var remoteCursor: String? = null

    // Like the DAO, importing the catalog forgets the remote cursor.
    override suspend fun replaceCatalog(version: Int, questions: List<QuestionDto>) {
        replaceCalls++
        this.questions.value = questions
        catalogVersion = version
        remoteCursor = null
    }

    override suspend fun getRemoteCursor(): String? = remoteCursor

    override suspend fun applyRemoteChanges(upserts: List<QuestionDto>, deletedNumbers: List<Int>, cursor: String) {
        val upsertedNumbers = upserts.map { it.number }.toSet()
        questions.value = questions.value
            .filter { it.number !in upsertedNumbers && it.number !in deletedNumbers } + upserts
        remoteCursor = cursor
    }
}
