package com.pisa.app.feature.moderation.domain.repository

import com.pisa.app.feature.moderation.domain.entity.ModerationItem

/**
 * Moderation of answers. Online only by design: decisions must reach the backend at once, and the queue is
 * only meaningful when current. Every call fails with [NotAModeratorException][com.pisa.app.feature.moderation.domain.entity.NotAModeratorException]
 * for users without the role.
 */
interface ModerationRepository {
    /** Answers waiting for review and reported answers, reported ones first. */
    suspend fun getQueue(): Result<List<ModerationItem>>

    /** Publishes the shown version of the answer and resolves its reports. */
    suspend fun publish(item: ModerationItem): Result<Unit>

    /** Rejects the shown version with [reason] (shown to the author) and resolves its reports. */
    suspend fun reject(item: ModerationItem, reason: String): Result<Unit>

    /** Removes the reports of the answer as unfounded and brings it back online. */
    suspend fun dismissReports(item: ModerationItem): Result<Unit>
}
