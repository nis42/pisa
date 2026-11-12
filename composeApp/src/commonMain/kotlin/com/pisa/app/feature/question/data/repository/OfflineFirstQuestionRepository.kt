package com.pisa.app.feature.question.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.pisa.app.core.util.suspendRunCatching
import com.pisa.app.feature.question.data.bundled.QuestionBundledDataSource
import com.pisa.app.feature.question.data.local.QuestionLocalDataSource
import com.pisa.app.feature.question.data.mapper.toDto
import com.pisa.app.feature.question.data.mapper.toEntity
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.entity.QuestionSearchQuery
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * Serves questions from the local database, the single source of truth. [sync] imports the catalog
 * bundled with the app whenever its version differs from the imported one.
 */
@Single
class OfflineFirstQuestionRepository(
    private val local: QuestionLocalDataSource,
    private val bundled: QuestionBundledDataSource,
) : QuestionRepository {

    override fun observeQuestions(): Flow<List<Question>> =
        local.observeQuestions().map { dtos -> dtos.map { it.toEntity() } }

    override fun observeQuestion(number: Int): Flow<Question?> =
        local.observeQuestion(number).map { it?.toEntity() }

    override fun observePagedQuestions(query: QuestionSearchQuery): Flow<PagingData<Question>> =
        Pager(PagingConfig(pageSize = PAGE_SIZE)) { local.questionsPagingSource(query.trimmed) }
            .flow
            .map { page -> page.map { it.toEntity() } }

    override suspend fun sync(): Result<Unit> = suspendRunCatching {
        val catalog = bundled.load()
        if (catalog.version != local.getCatalogVersion()) {
            local.replaceCatalog(catalog.version, catalog.questions.map { it.toDto() })
        }
    }

    companion object {
        const val PAGE_SIZE: Int = 30
    }
}
