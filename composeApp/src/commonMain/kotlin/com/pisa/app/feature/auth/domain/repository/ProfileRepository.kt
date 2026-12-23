package com.pisa.app.feature.auth.domain.repository

import com.pisa.app.feature.auth.domain.entity.Profile
import kotlinx.coroutines.flow.Flow

/** Domain contract for the signed-in user's [Profile]; implemented in the data layer (offline-first). */
interface ProfileRepository {
    /** Emits the signed-in user's profile ([Profile.Empty] if never set), or `null` while signed out. */
    fun observeProfile(): Flow<Profile?>

    /**
     * Stores the profile of the signed-in user locally and tries to sync it. Fails if nobody is signed
     * in or the local save fails; a failed sync is not a failure, the change stays queued.
     */
    suspend fun saveProfile(displayName: String?, publishAnswersByDefault: Boolean): Result<Unit>

    /** Pushes a pending profile change and pulls the stored profile. Does nothing while signed out. */
    suspend fun sync(): Result<Unit>

    /** Runs [sync] whenever a user signs in (and at start if one is), emitting each result. Never completes. */
    fun syncWhenSignedIn(): Flow<Result<Unit>>
}
