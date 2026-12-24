package com.pisa.app.feature.auth.data.repository

import com.pisa.app.core.auth.SessionStore
import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.core.util.AppLog
import com.pisa.app.core.util.suspendRunCatching
import com.pisa.app.feature.auth.data.local.ProfileDto
import com.pisa.app.feature.auth.data.local.ProfileLocalDataSource
import com.pisa.app.feature.auth.data.mapper.toDto
import com.pisa.app.feature.auth.data.mapper.toEntity
import com.pisa.app.feature.auth.data.mapper.toRemoteDto
import com.pisa.app.feature.auth.data.remote.ProfileRemoteDataSource
import com.pisa.app.feature.auth.domain.entity.DisplayNameNeedsConnectionException
import com.pisa.app.feature.auth.domain.entity.DisplayNameTakenException
import com.pisa.app.feature.auth.domain.entity.Profile
import kotlin.coroutines.cancellation.CancellationException
import com.pisa.app.feature.auth.domain.repository.ProfileRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The profile lives in the local database (per user), the single source of truth. A save is stored as
 * [SyncStatus.PENDING] and then synced; a failed sync is not a failed save, the change stays queued.
 * Exception: a new display name must be unique, so changing it needs a connection (see saveWithNewName).
 */
@Single
class OfflineFirstProfileRepository(
    private val local: ProfileLocalDataSource,
    private val remote: ProfileRemoteDataSource,
    private val sessions: SessionStore,
    private val clock: Clock,
) : ProfileRepository {

    private val syncMutex = Mutex()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeProfile(): Flow<Profile?> =
        sessions.observe()
            .map { it?.userId }
            .distinctUntilChanged()
            .flatMapLatest { userId ->
                if (userId == null) flowOf(null) else local.observe(userId).map { it?.toEntity() ?: Profile.Empty }
            }

    override suspend fun saveProfile(displayName: String?, publishAnswersByDefault: Boolean): Result<Unit> =
        suspendRunCatching {
            val userId = checkNotNull(sessions.get()?.userId) { "saving a profile needs a signed-in user" }
            val profile = ProfileDto(
                userId = userId,
                displayName = displayName,
                publishAnswersByDefault = publishAnswersByDefault,
                updatedAtMillis = clock.now().toEpochMilliseconds(),
                syncStatus = SyncStatus.PENDING,
            )
            if (displayName != local.get(userId)?.displayName) {
                saveWithNewName(profile)
            } else {
                local.upsert(profile)
                // Best effort and bounded, so saving offline doesn't hang the caller.
                if (withTimeoutOrNull(SAVE_SYNC_TIMEOUT) { sync() } == null) {
                    AppLog.warn(TAG, "sync after save took longer than $SAVE_SYNC_TIMEOUT, the profile stays pending")
                }
            }
        }

    /**
     * A new display name must be unique, which only the backend can check: it is pushed first and stored locally
     * only once accepted. Fails with [DisplayNameTakenException], or [DisplayNameNeedsConnectionException] if the
     * backend can't be reached; the local profile then stays as it was.
     */
    private suspend fun saveWithNewName(profile: ProfileDto) = syncMutex.withLock {
        try {
            remote.push(profile.toRemoteDto())
        } catch (e: DisplayNameTakenException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw DisplayNameNeedsConnectionException(e)
        }
        local.upsert(profile.copy(syncStatus = SyncStatus.SYNCED))
    }

    override suspend fun sync(): Result<Unit> = suspendRunCatching {
        val userId = sessions.get()?.userId
        if (userId == null) {
            AppLog.info(TAG, "sync skipped: no signed-in user")
            return@suspendRunCatching
        }
        syncMutex.withLock {
            local.get(userId)?.takeIf { it.syncStatus == SyncStatus.PENDING }?.let { pending -> pushPending(pending) }
            val stored = remote.fetch(userId)
            if (stored != null) local.upsertSyncedIfNotPending(stored.toDto())
        }
    }.onFailure { AppLog.warn(TAG, "sync failed, a pending profile change stays pending", it) }

    /**
     * Pushes a pending change. A name saved offline before names were unique may be taken by now: then the name
     * stored in the backend (or none) is kept, so the rest of the change (the publishing default) still syncs.
     */
    private suspend fun pushPending(pending: ProfileDto) {
        try {
            remote.push(pending.toRemoteDto())
            local.markSynced(pending)
        } catch (e: DisplayNameTakenException) {
            AppLog.warn(TAG, "pending display name is taken, keeping the stored one", e)
            val withoutName = pending.copy(displayName = remote.fetch(pending.userId)?.displayName)
            remote.push(withoutName.toRemoteDto())
            local.upsert(withoutName.copy(syncStatus = SyncStatus.SYNCED))
        }
    }

    // Only the user id matters: refreshed tokens re-emit the session but must not trigger another sync.
    override fun syncWhenSignedIn(): Flow<Result<Unit>> =
        sessions.observe()
            .map { it?.userId }
            .distinctUntilChanged()
            .filterNotNull()
            .map { sync() }

    companion object {
        private const val TAG = "ProfileSync"

        val SAVE_SYNC_TIMEOUT: Duration = 5.seconds
    }
}
