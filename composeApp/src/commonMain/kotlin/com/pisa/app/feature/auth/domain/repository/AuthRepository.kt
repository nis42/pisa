package com.pisa.app.feature.auth.domain.repository

import com.pisa.app.feature.auth.domain.entity.SignUpResult
import com.pisa.app.feature.auth.domain.entity.User
import kotlinx.coroutines.flow.Flow

/** Domain contract for the user account; implemented in the data layer. */
interface AuthRepository {
    /** Emits the signed-in user, or `null` while signed out. */
    fun observeUser(): Flow<User?>

    /** Signs in; failures carry an [com.pisa.app.feature.auth.domain.entity.AuthException] where the cause is known. */
    suspend fun signIn(email: String, password: String): Result<Unit>

    suspend fun signUp(email: String, password: String): Result<SignUpResult>

    /** Signs out of this device. Never fails: the local session is dropped even if the server can't be reached. */
    suspend fun signOut()
}
