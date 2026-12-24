package com.pisa.app.feature.auth.fake

import com.pisa.app.feature.auth.data.remote.ProfileRemoteDataSource
import com.pisa.app.feature.auth.data.remote.ProfileRemoteDto
import com.pisa.app.feature.auth.domain.entity.DisplayNameTakenException

/**
 * Mirrors the backend table: one row per user, a push keeps the newer `updated_at` (`profiles_keep_newest`),
 * and display names in [takenNames] belong to other users (like the unique index).
 */
class FakeProfileRemoteDataSource : ProfileRemoteDataSource {
    val rows: MutableMap<String, ProfileRemoteDto> = mutableMapOf()

    /** Display names other users already have; pushing one fails with [DisplayNameTakenException]. */
    val takenNames: MutableSet<String> = mutableSetOf()

    /** When set, [push] and [fetch] throw it, like an unreachable backend. */
    var error: Exception? = null

    /** Every accepted push, in call order. */
    val pushes: MutableList<ProfileRemoteDto> = mutableListOf()

    /**
     * Every call in order (`push`, `push-taken` for a push rejected because of the name, `fetch`), so tests can
     * check the order of pushing and pulling.
     */
    val calls: MutableList<String> = mutableListOf()

    override suspend fun push(profile: ProfileRemoteDto) {
        error?.let { throw it }
        if (profile.displayName in takenNames) {
            calls += "push-taken"
            throw DisplayNameTakenException()
        }
        calls += "push"
        pushes += profile
        val existing = rows[profile.userId]
        if (existing == null || profile.updatedAt > existing.updatedAt) rows[profile.userId] = profile
    }

    override suspend fun fetch(userId: String): ProfileRemoteDto? {
        error?.let { throw it }
        calls += "fetch"
        return rows[userId]
    }
}
