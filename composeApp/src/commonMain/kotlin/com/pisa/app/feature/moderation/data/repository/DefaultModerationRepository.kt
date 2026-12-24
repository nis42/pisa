package com.pisa.app.feature.moderation.data.repository

import com.pisa.app.core.util.AppLog
import com.pisa.app.core.util.suspendRunCatching
import com.pisa.app.feature.moderation.data.mapper.toEntity
import com.pisa.app.feature.moderation.data.remote.DismissReportsRemoteDto
import com.pisa.app.feature.moderation.data.remote.ModerationRemoteDataSource
import com.pisa.app.feature.moderation.data.remote.ReviewAnswerRemoteDto
import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.moderation.domain.repository.ModerationRepository
import org.koin.core.annotation.Single

/**
 * Moderation straight against the backend. A deliberate exception to offline-first (see
 * [ModerationRepository]): nothing is cached, every call needs a connection.
 */
@Single
class DefaultModerationRepository(
    private val remote: ModerationRemoteDataSource,
) : ModerationRepository {

    override suspend fun getQueue(): Result<List<ModerationItem>> = suspendRunCatching {
        remote.fetchQueue().map { it.toEntity() }
    }.onFailure { AppLog.warn(TAG, "loading the moderation queue failed", it) }

    override suspend fun publish(item: ModerationItem): Result<Unit> = review(item, decision = "publish", reason = null)

    override suspend fun reject(item: ModerationItem, reason: String): Result<Unit> =
        review(item, decision = "reject", reason = reason)

    private suspend fun review(item: ModerationItem, decision: String, reason: String?): Result<Unit> =
        suspendRunCatching {
            remote.review(
                ReviewAnswerRemoteDto(
                    authorId = item.authorId,
                    questionNumber = item.questionNumber,
                    seenUpdatedAt = item.version,
                    decision = decision,
                    reason = reason,
                ),
            )
            AppLog.info(TAG, "$decision: answer of ${item.authorId} to question ${item.questionNumber}")
        }.onFailure { AppLog.warn(TAG, "$decision failed for question ${item.questionNumber}", it) }

    override suspend fun dismissReports(item: ModerationItem): Result<Unit> = suspendRunCatching {
        remote.dismissReports(DismissReportsRemoteDto(item.authorId, item.questionNumber))
        AppLog.info(TAG, "dismissed reports of the answer of ${item.authorId} to question ${item.questionNumber}")
    }.onFailure { AppLog.warn(TAG, "dismissing reports failed for question ${item.questionNumber}", it) }

    private companion object {
        const val TAG = "Moderation"
    }
}
