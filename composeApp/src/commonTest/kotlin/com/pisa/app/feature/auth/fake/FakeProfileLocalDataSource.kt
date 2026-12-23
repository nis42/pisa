package com.pisa.app.feature.auth.fake

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.auth.data.local.ProfileDto
import com.pisa.app.feature.auth.data.local.ProfileLocalDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Mirrors the DAO: one row per user, a pending row wins over pulls, markSynced is conditional. */
class FakeProfileLocalDataSource : ProfileLocalDataSource {
    val profiles = MutableStateFlow<Map<String, ProfileDto>>(emptyMap())

    /** When set, [upsert] throws it, e.g. to simulate a failing database write. */
    var upsertError: Exception? = null

    /** Runs right before [markSynced] looks at the row, so tests can simulate an edit during a push. */
    var beforeMarkSynced: (() -> Unit)? = null

    override fun observe(userId: String): Flow<ProfileDto?> = profiles.map { it[userId] }

    override suspend fun get(userId: String): ProfileDto? = profiles.value[userId]

    override suspend fun upsert(profile: ProfileDto) {
        upsertError?.let { throw it }
        profiles.value = profiles.value + (profile.userId to profile)
    }

    override suspend fun markSynced(profile: ProfileDto) {
        beforeMarkSynced?.invoke()
        val current = profiles.value[profile.userId] ?: return
        if (current.displayName == profile.displayName &&
            current.publishAnswersByDefault == profile.publishAnswersByDefault &&
            current.updatedAtMillis == profile.updatedAtMillis &&
            current.syncStatus == SyncStatus.PENDING
        ) {
            profiles.value = profiles.value + (profile.userId to current.copy(syncStatus = SyncStatus.SYNCED))
        }
    }

    override suspend fun upsertSyncedIfNotPending(remote: ProfileDto) {
        val local = profiles.value[remote.userId]
        val replaceable = local == null ||
            (local.syncStatus != SyncStatus.PENDING && remote.updatedAtMillis >= local.updatedAtMillis)
        if (replaceable) profiles.value = profiles.value + (remote.userId to remote.copy(syncStatus = SyncStatus.SYNCED))
    }
}
