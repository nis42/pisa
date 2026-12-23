package com.pisa.app.feature.auth.data.local

import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single

/** Local (Room) access for profiles, the single source of truth the UI observes. */
interface ProfileLocalDataSource {
    fun observe(userId: String): Flow<ProfileDto?>

    suspend fun get(userId: String): ProfileDto?

    suspend fun upsert(profile: ProfileDto)

    /** Marks [profile] as synced, unless it was changed since (then it stays pending). */
    suspend fun markSynced(profile: ProfileDto)

    /** Stores a pulled profile as synced; a pending local change is never overwritten. */
    suspend fun upsertSyncedIfNotPending(remote: ProfileDto)
}

@Single
class RoomProfileLocalDataSource(
    private val dao: ProfileDao,
) : ProfileLocalDataSource {
    override fun observe(userId: String): Flow<ProfileDto?> = dao.observe(userId)
    override suspend fun get(userId: String): ProfileDto? = dao.get(userId)
    override suspend fun upsert(profile: ProfileDto) = dao.upsert(profile)
    override suspend fun markSynced(profile: ProfileDto) =
        dao.markSynced(profile.userId, profile.displayName, profile.publishAnswersByDefault, profile.updatedAtMillis)

    override suspend fun upsertSyncedIfNotPending(remote: ProfileDto) = dao.upsertSyncedIfNotPending(remote)
}
