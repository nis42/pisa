package com.pisa.app.feature.moderation.fake

import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.moderation.domain.repository.ModerationRepository

/** In-memory [ModerationRepository]: tests set [queue] and the decision results, and read the recorded calls. */
class FakeModerationRepository(
    var queue: Result<List<ModerationItem>> = Result.success(emptyList()),
) : ModerationRepository {

    var getQueueCalls: Int = 0
        private set

    val published = mutableListOf<ModerationItem>()
    val rejected = mutableListOf<Pair<ModerationItem, String>>()
    val dismissed = mutableListOf<ModerationItem>()

    var publishResult: Result<Unit> = Result.success(Unit)
    var rejectResult: Result<Unit> = Result.success(Unit)
    var dismissResult: Result<Unit> = Result.success(Unit)

    override suspend fun getQueue(): Result<List<ModerationItem>> {
        getQueueCalls++
        return queue
    }

    override suspend fun publish(item: ModerationItem): Result<Unit> {
        published += item
        return publishResult
    }

    override suspend fun reject(item: ModerationItem, reason: String): Result<Unit> {
        rejected += item to reason
        return rejectResult
    }

    override suspend fun dismissReports(item: ModerationItem): Result<Unit> {
        dismissed += item
        return dismissResult
    }
}
