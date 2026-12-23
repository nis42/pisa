package com.pisa.app.feature.auth.fake

import com.pisa.app.feature.auth.domain.entity.Profile
import com.pisa.app.feature.auth.domain.repository.ProfileRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [ProfileRepository]: tests set [profile] directly (`null` = signed out). */
class FakeProfileRepository(
    initial: Profile? = null,
    var saveResult: Result<Unit> = Result.success(Unit),
) : ProfileRepository {
    val profile = MutableStateFlow(initial)

    /** Every [saveProfile] call: display name and publishing default. */
    val saved = mutableListOf<Pair<String?, Boolean>>()

    /** When set, [saveProfile] suspends until it completes, so tests can observe the in-flight state. */
    var saveGate: CompletableDeferred<Unit>? = null

    override fun observeProfile(): Flow<Profile?> = profile

    /** Like the real repository: a successful save is stored as not yet synced. */
    override suspend fun saveProfile(displayName: String?, publishAnswersByDefault: Boolean): Result<Unit> {
        saved += displayName to publishAnswersByDefault
        saveGate?.await()
        if (saveResult.isSuccess) {
            profile.value = Profile(displayName, publishAnswersByDefault, isSynced = false)
        }
        return saveResult
    }

    var syncResult: Result<Unit> = Result.success(Unit)
    var syncCalls: Int = 0
        private set

    override suspend fun sync(): Result<Unit> {
        syncCalls++
        return syncResult
    }

    /** Tests emit the results of "sync when signed in" here. */
    val signedInSyncResults = MutableSharedFlow<Result<Unit>>()

    override fun syncWhenSignedIn(): Flow<Result<Unit>> = signedInSyncResults
}
