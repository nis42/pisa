package com.pisa.app.feature.auth.data.repository

import app.cash.turbine.test
import com.pisa.app.core.auth.AuthSession
import com.pisa.app.core.auth.AuthUserDto
import com.pisa.app.core.auth.FakeSessionStore
import com.pisa.app.core.auth.TokenResponseDto
import com.pisa.app.core.auth.fakeJwt
import com.pisa.app.core.auth.fakeJwtWithPayload
import com.pisa.app.feature.auth.data.remote.AuthRemoteDataSource
import com.pisa.app.feature.auth.domain.entity.AuthError
import com.pisa.app.feature.auth.domain.entity.AuthException
import com.pisa.app.feature.auth.domain.entity.SignUpResult
import com.pisa.app.feature.auth.domain.entity.User
import com.pisa.app.feature.auth.domain.entity.UserRole
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DefaultAuthRepositoryTest {

    private class FakeAuthRemoteDataSource : AuthRemoteDataSource {
        var signInResult: Result<TokenResponseDto> = Result.success(token())
        var signUpResult: Result<TokenResponseDto?> = Result.success(token())
        var signOutError: Exception? = null
        val signedOutTokens = mutableListOf<String>()

        override suspend fun signIn(email: String, password: String): TokenResponseDto = signInResult.getOrThrow()

        override suspend fun signUp(email: String, password: String): TokenResponseDto? = signUpResult.getOrThrow()

        override suspend fun signOut(accessToken: String) {
            signedOutTokens += accessToken
            signOutError?.let { throw it }
        }
    }

    private val remote = FakeAuthRemoteDataSource()
    private val sessions = FakeSessionStore()
    private val repository = DefaultAuthRepository(remote, sessions)

    @Test
    fun `observeUser maps the stored session to a user`() = runTest {
        sessions.session.value = AuthSession("access", "refresh", userId = "user-1", email = "a@b.de")

        repository.observeUser().test {
            assertEquals(User(id = "user-1", email = "a@b.de"), awaitItem())
        }
    }

    @Test
    fun `observeUser takes the role from the session token`() = runTest {
        val token = fakeJwtWithPayload("""{"app_metadata":{"role":"moderator"}}""")
        sessions.session.value = AuthSession(token, "refresh", userId = "user-1", email = "a@b.de")

        repository.observeUser().test {
            assertEquals(User(id = "user-1", email = "a@b.de", role = UserRole.MODERATOR), awaitItem())
        }
    }

    @Test
    fun `observeUser follows a changed role but not a plain token refresh`() = runTest {
        sessions.session.value = AuthSession(fakeJwt(exp = 1), "refresh", userId = "user-1", email = null)

        repository.observeUser().test {
            assertEquals(UserRole.USER, awaitItem()?.role)

            // A refreshed token without a role change: nothing new to show
            sessions.session.value = AuthSession(fakeJwt(exp = 2), "refresh-2", userId = "user-1", email = null)
            expectNoEvents()

            // The next refresh carries the new role
            val promoted = fakeJwtWithPayload("""{"exp":3,"app_metadata":{"role":"admin"}}""")
            sessions.session.value = AuthSession(promoted, "refresh-3", userId = "user-1", email = null)
            assertEquals(UserRole.ADMIN, awaitItem()?.role)
        }
    }

    @Test
    fun `observeUser emits null while signed out`() = runTest {
        repository.observeUser().test {
            assertNull(awaitItem())
        }
    }

    @Test
    fun `sign in stores the session`() = runTest {
        val result = repository.signIn("a@b.de", "geheim")

        assertTrue(result.isSuccess)
        assertEquals(AuthSession("access", "refresh", userId = "user-1", email = "a@b.de"), sessions.session.value)
    }

    @Test
    fun `failed sign in stores nothing and reports the reason`() = runTest {
        remote.signInResult = Result.failure(AuthException(AuthError.INVALID_CREDENTIALS))

        val result = repository.signIn("a@b.de", "falsch")

        assertEquals(AuthError.INVALID_CREDENTIALS, (result.exceptionOrNull() as AuthException).error)
        assertNull(sessions.session.value)
    }

    @Test
    fun `sign up that returns a session signs in`() = runTest {
        val result = repository.signUp("a@b.de", "geheim")

        assertEquals(SignUpResult.SIGNED_IN, result.getOrNull())
        assertEquals("access", sessions.session.value?.accessToken)
    }

    @Test
    fun `sign up that needs confirmation stores no session`() = runTest {
        remote.signUpResult = Result.success(null)

        val result = repository.signUp("a@b.de", "geheim")

        assertEquals(SignUpResult.CONFIRMATION_REQUIRED, result.getOrNull())
        assertNull(sessions.session.value)
    }

    @Test
    fun `sign out drops the session and revokes it on the server`() = runTest {
        sessions.session.value = AuthSession("access", "refresh", userId = "user-1", email = null)

        repository.signOut()

        assertNull(sessions.session.value)
        assertEquals(listOf("access"), remote.signedOutTokens)
    }

    @Test
    fun `sign out works offline`() = runTest {
        sessions.session.value = AuthSession("access", "refresh", userId = "user-1", email = null)
        remote.signOutError = IllegalStateException("offline")

        repository.signOut()

        assertNull(sessions.session.value)
    }

    private companion object {
        fun token() = TokenResponseDto(
            accessToken = "access",
            refreshToken = "refresh",
            user = AuthUserDto(id = "user-1", email = "a@b.de"),
        )
    }
}
