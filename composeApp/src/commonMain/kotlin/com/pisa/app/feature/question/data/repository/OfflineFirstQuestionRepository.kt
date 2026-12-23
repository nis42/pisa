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
import com.pisa.app.feature.question.data.remote.QuestionRemoteDataSource
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.entity.QuestionSearchQuery
import com.pisa.app.feature.question.domain.repository.QuestionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * Serves questions from the local database, the single source of truth.
 *
 * [sync] first imports the catalog bundled with the app whenever its version differs from the imported
 * one, so the app works offline from the first start. Then it pulls the questions the backend changed
 * since the last pull. The catalog is read-only for the app, so there is nothing to push and no
 * conflict: the backend wins. A failed pull keeps the questions already stored.
 */
@Single
class OfflineFirstQuestionRepository(
    private val local: QuestionLocalDataSource,
    private val bundled: QuestionBundledDataSource,
    private val remote: QuestionRemoteDataSource,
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
        importBundledCatalog()
        pullRemoteChanges()
    }

    private suspend fun importBundledCatalog() {
        val catalog = bundled.load()
        if (catalog.version != local.getCatalogVersion()) {
            local.replaceCatalog(catalog.version, catalog.questions.map { it.toDto() })
        }
    }

    /**
     * Fetches all changes since the stored cursor page by page, then applies them in one transaction
     * so the cursor only moves together with the questions it covers.
     */
    private suspend fun pullRemoteChanges() {
        val since = local.getRemoteCursor()
        val changes = buildList {
            var offset = 0
            do {
                val page = remote.fetchChanges(since = since, offset = offset, limit = REMOTE_PAGE_SIZE)
                addAll(page)
                offset += page.size
            } while (page.size == REMOTE_PAGE_SIZE)
        }
        if (changes.isEmpty()) return
        val (deleted, kept) = changes.partition { it.deleted }
        local.applyRemoteChanges(
            upserts = kept.map { it.toDto() },
            deletedNumbers = deleted.map { it.number },
            // Same offset and format on every row, so the string order is the time order.
            cursor = changes.maxOf { it.updatedAt },
        )
    }

    companion object {
        const val PAGE_SIZE: Int = 30

        /** Rows per request to the backend, below PostgREST's default limit of 1000. */
        const val REMOTE_PAGE_SIZE: Int = 500
    }
}
