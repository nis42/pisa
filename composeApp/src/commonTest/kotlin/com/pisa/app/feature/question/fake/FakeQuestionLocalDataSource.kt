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

    // Mirrors the DAO's `ORDER BY number`.
    override fun observeQuestions(): Flow<List<QuestionDto>> =
        questions.map { dtos -> dtos.sortedBy { it.number } }

    override fun observeQuestion(number: Int): Flow<QuestionDto?> =
        questions.map { dtos -> dtos.firstOrNull { it.number == number } }

    override fun questionsPagingSource(): PagingSource<Int, QuestionDto> =
        questions.value.sortedBy { it.number }.asPagingSourceFactory().invoke()

    override suspend fun getCatalogVersion(): Int? = catalogVersion

    override suspend fun replaceCatalog(version: Int, questions: List<QuestionDto>) {
        replaceCalls++
        this.questions.value = questions
        catalogVersion = version
    }
}
