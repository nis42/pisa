package com.pisa.app.feature.auth.fake

import com.pisa.app.feature.auth.data.remote.ProfileRemoteDataSource
import com.pisa.app.feature.auth.data.remote.ProfileRemoteDto

/** Mirrors the backend table: one row per user, a push keeps the newer `updated_at` (`profiles_keep_newest`). */
class FakeProfileRemoteDataSource : ProfileRemoteDataSource {
    val rows: MutableMap<String, ProfileRemoteDto> = mutableMapOf()

    /** When set, [push] and [fetch] throw it, like an unreachable backend. */
    var error: Exception? = null

    /** Every pushed profile, in call order. */
    val pushes: MutableList<ProfileRemoteDto> = mutableListOf()

    /** Every call (`push` / `fetch`), in order, so tests can check pushing happens before pulling. */
    val calls: MutableList<String> = mutableListOf()

    override suspend fun push(profile: ProfileRemoteDto) {
        error?.let { throw it }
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
