package com.pisa.app.feature.question.fake

import com.pisa.app.feature.question.data.remote.QuestionRemoteDataSource
import com.pisa.app.feature.question.data.remote.QuestionRemoteDto

/** Serves [rows] like the backend: filtered by `updated_at > since`, ordered, paged. */
class FakeQuestionRemoteDataSource(
    var rows: List<QuestionRemoteDto> = emptyList(),
) : QuestionRemoteDataSource {
    /** When set, [fetchChanges] throws it, like an unreachable backend. */
    var error: Exception? = null

    /** The `since` values requested, in call order. */
    val requestedSince: MutableList<String?> = mutableListOf()

    override suspend fun fetchChanges(since: String?, offset: Int, limit: Int): List<QuestionRemoteDto> {
        requestedSince += since
        error?.let { throw it }
        return rows
            .filter { since == null || it.updatedAt > since }
            .sortedWith(compareBy({ it.updatedAt }, { it.number }))
            .drop(offset)
            .take(limit)
    }
}
