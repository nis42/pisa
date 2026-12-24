package com.pisa.app.feature.moderation.fake

import com.pisa.app.feature.moderation.data.remote.DismissReportsRemoteDto
import com.pisa.app.feature.moderation.data.remote.ModerationItemRemoteDto
import com.pisa.app.feature.moderation.data.remote.ModerationRemoteDataSource
import com.pisa.app.feature.moderation.data.remote.ReviewAnswerRemoteDto

/** Records the calls of the moderation functions; [queue] is what `moderation_queue` returns. */
class FakeModerationRemoteDataSource : ModerationRemoteDataSource {
    val queue: MutableList<ModerationItemRemoteDto> = mutableListOf()

    /** When set, every call throws it (e.g. [NotAModeratorException][com.pisa.app.feature.moderation.domain.entity.NotAModeratorException]). */
    var error: Exception? = null

    val reviews: MutableList<ReviewAnswerRemoteDto> = mutableListOf()
    val dismissals: MutableList<DismissReportsRemoteDto> = mutableListOf()

    override suspend fun fetchQueue(): List<ModerationItemRemoteDto> {
        error?.let { throw it }
        return queue.toList()
    }

    override suspend fun review(review: ReviewAnswerRemoteDto) {
        error?.let { throw it }
        reviews += review
    }

    override suspend fun dismissReports(dismiss: DismissReportsRemoteDto) {
        error?.let { throw it }
        dismissals += dismiss
    }
}
