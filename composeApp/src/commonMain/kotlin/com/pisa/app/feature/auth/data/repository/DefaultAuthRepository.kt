package com.pisa.app.feature.auth.data.repository

import com.pisa.app.core.auth.SessionStore
import com.pisa.app.core.auth.appRole
import com.pisa.app.core.auth.toSession
import com.pisa.app.core.util.suspendRunCatching
import com.pisa.app.feature.auth.data.remote.AuthRemoteDataSource
import com.pisa.app.feature.auth.domain.entity.SignUpResult
import com.pisa.app.feature.auth.domain.entity.User
import com.pisa.app.feature.auth.domain.entity.UserRole
import com.pisa.app.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * Talks to Supabase Auth and keeps the resulting session in the [SessionStore], which the shared HTTP
 * client uses to authorize requests. Not offline-first: signing in needs a connection, but the stored
 * session keeps the user signed in while offline.
 */
@Single
class DefaultAuthRepository(
    private val remote: AuthRemoteDataSource,
    private val sessions: SessionStore,
) : AuthRepository {

    override fun observeUser(): Flow<User?> =
        sessions.observe().map { session ->
            session?.let { User(id = it.userId, email = it.email, role = UserRole.fromClaim(it.appRole)) }
        }.distinctUntilChanged()

    override suspend fun signIn(email: String, password: String): Result<Unit> = suspendRunCatching {
        sessions.save(remote.signIn(email, password).toSession())
    }

    override suspend fun signUp(email: String, password: String): Result<SignUpResult> = suspendRunCatching {
        val token = remote.signUp(email, password)
        if (token == null) {
            SignUpResult.CONFIRMATION_REQUIRED
        } else {
            sessions.save(token.toSession())
            SignUpResult.SIGNED_IN
        }
    }

    override suspend fun signOut() {
        val session = sessions.get()
        // Drop the local session first so signing out never depends on the network.
        sessions.clear()
        if (session != null) suspendRunCatching { remote.signOut(session.accessToken) }
    }
}
