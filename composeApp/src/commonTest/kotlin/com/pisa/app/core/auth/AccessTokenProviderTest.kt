package com.pisa.app.core.auth

import com.pisa.app.core.auth.AccessTokenProvider.RefreshResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

class AccessTokenProviderTest {

    private val now = Instant.fromEpochSeconds(1_000_000)
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private fun session(token: String) =
        AuthSession(accessToken = token, refreshToken = "refresh-$token", userId = "user-1", email = "a@b.de")

    private val validToken = fakeJwt(exp = 1_000_000 + 3_600)
    private val expiringToken = fakeJwt(exp = 1_000_000 + 30)
    private val expiredToken = fakeJwt(exp = 1_000_000 - 10)

    private var refreshCalls = 0
    private var refreshResult: RefreshResult = RefreshResult.Unavailable

    private fun provider(store: SessionStore) = AccessTokenProvider(store, clock) {
        refreshCalls++
        refreshResult
    }

    @Test
    fun `no token while signed out`() = runTest {
        assertNull(provider(FakeSessionStore()).validAccessToken())
        assertEquals(0, refreshCalls)
    }

    @Test
    fun `a token that is valid for a while is used without refreshing`() = runTest {
        val store = FakeSessionStore(session(validToken))

        assertEquals(validToken, provider(store).validAccessToken())
        assertEquals(0, refreshCalls)
    }

    @Test
    fun `a token close to expiry is refreshed and the new session is stored`() = runTest {
        // Given
        val store = FakeSessionStore(session(expiringToken))
        refreshResult = RefreshResult.Refreshed(session(validToken))

        // When
        val token = provider(store).validAccessToken()

        // Then
        assertEquals(validToken, token)
        assertEquals(session(validToken), store.session.value)
        assertEquals(1, refreshCalls)
    }

    @Test
    fun `an expired token is refreshed too`() = runTest {
        val store = FakeSessionStore(session(expiredToken))
        refreshResult = RefreshResult.Refreshed(session(validToken))

        assertEquals(validToken, provider(store).validAccessToken())
    }

    @Test
    fun `a rejected refresh token signs the user out`() = runTest {
        // Given
        val store = FakeSessionStore(session(expiredToken))
        refreshResult = RefreshResult.Rejected

        // When
        val token = provider(store).validAccessToken()

        // Then
        assertNull(token)
        assertNull(store.session.value)
    }

    @Test
    fun `when refreshing is temporarily impossible the session is kept`() = runTest {
        // Given
        val store = FakeSessionStore(session(expiredToken))
        refreshResult = RefreshResult.Unavailable

        // When
        val token = provider(store).validAccessToken()

        // Then
        assertEquals(expiredToken, token)
        assertEquals(session(expiredToken), store.session.value)
    }

    @Test
    fun `a token that is not a readable jwt is used as is`() = runTest {
        val store = FakeSessionStore(session("opaque-token"))

        assertEquals("opaque-token", provider(store).validAccessToken())
        assertEquals(0, refreshCalls)
    }
}
