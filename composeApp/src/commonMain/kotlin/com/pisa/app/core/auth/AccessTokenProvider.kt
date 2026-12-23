package com.pisa.app.core.auth

import com.pisa.app.core.util.AppLog
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/**
 * Hands out an access token that is still valid for the next moments, refreshing it first if it is
 * about to expire. Refreshes are serialized, so concurrent requests trigger a single refresh.
 *
 * @param refresh exchanges the refresh token of the given session for a new session, or returns
 *   `null` if that is not possible; the new session is stored by the caller of this class.
 */
class AccessTokenProvider(
    private val store: SessionStore,
    private val clock: Clock,
    private val refresh: suspend (AuthSession) -> RefreshResult,
) {
    private val mutex = Mutex()

    /** Outcome of a refresh attempt. */
    sealed interface RefreshResult {
        data class Refreshed(val session: AuthSession) : RefreshResult

        /** The refresh token was rejected: the user has to sign in again. */
        data object Rejected : RefreshResult

        /** Temporarily not possible (server error), keep the current session. */
        data object Unavailable : RefreshResult
    }

    /** The token to authorize a request with, or `null` while signed out. */
    suspend fun validAccessToken(): String? = mutex.withLock {
        val session = store.get()
        if (session == null) {
            AppLog.info(TAG, "no session, request goes out anonymously")
            return null
        }
        if (!session.isExpiring()) return session.accessToken
        AppLog.info(TAG, "access token is expired or about to expire, refreshing")
        when (val result = refresh(session)) {
            is RefreshResult.Refreshed -> {
                store.save(result.session)
                AppLog.info(TAG, "session refreshed")
                result.session.accessToken
            }
            RefreshResult.Rejected -> {
                AppLog.warn(TAG, "refresh token was rejected by the server, signing out")
                store.clear()
                null
            }
            RefreshResult.Unavailable -> {
                AppLog.warn(TAG, "refreshing is temporarily not possible, using the old token")
                session.accessToken
            }
        }
    }

    private fun AuthSession.isExpiring(): Boolean {
        val expiresAt = accessToken.jwtExpiresAtEpochSeconds() ?: return false
        return clock.now().epochSeconds + EXPIRY_LEEWAY_SECONDS >= expiresAt
    }

    private companion object {
        const val TAG = "Session"
        const val EXPIRY_LEEWAY_SECONDS: Long = 60
    }
}
