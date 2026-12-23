package com.pisa.app.core.auth

import kotlinx.coroutines.flow.Flow

/**
 * Persists the current [AuthSession]. Shared infrastructure: the HTTP client reads it to authorize
 * requests, the auth feature writes it on sign-in / sign-out, other features read the user id.
 * Implemented by [SecureSessionStore] on top of the platform's protected storage.
 */
interface SessionStore {
    /** Emits the current session, or `null` while signed out. */
    fun observe(): Flow<AuthSession?>

    suspend fun get(): AuthSession?

    suspend fun save(session: AuthSession)

    suspend fun clear()
}
