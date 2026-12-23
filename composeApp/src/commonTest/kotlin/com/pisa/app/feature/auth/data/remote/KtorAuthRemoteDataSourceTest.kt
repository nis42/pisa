package com.pisa.app.feature.auth.data.remote

import com.pisa.app.core.config.AppConfig
import com.pisa.app.core.network.createHttpClient
import com.pisa.app.feature.auth.domain.entity.AuthError
import com.pisa.app.feature.auth.domain.entity.AuthException
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KtorAuthRemoteDataSourceTest {

    private val config = AppConfig(apiBaseUrl = "https://example.supabase.co/", apiKey = "public-key")
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val requests = mutableListOf<HttpRequestData>()

    private fun dataSource(status: HttpStatusCode, body: String) = KtorAuthRemoteDataSource(
        createHttpClient(MockEngine { request -> requests += request; respond(body, status, json) }, config),
    )

    private val sessionBody =
        """{"access_token":"access","refresh_token":"refresh","expires_in":3600,"user":{"id":"user-1","email":"a@b.de"}}"""

    @Test
    fun `sign in posts the credentials to the password grant and returns the session`() = runTest {
        // When
        val token = dataSource(HttpStatusCode.OK, sessionBody).signIn("a@b.de", "geheim")

        // Then
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/auth/v1/token", request.url.encodedPath)
        assertEquals("grant_type=password", request.url.encodedQuery)
        assertEquals("public-key", request.headers["apikey"])
        assertEquals("""{"email":"a@b.de","password":"geheim"}""", (request.body as TextContent).text)
        assertEquals("access", token.accessToken)
        assertEquals("refresh", token.refreshToken)
        assertEquals("user-1", token.user.id)
    }

    @Test
    fun `sign in with wrong credentials fails with invalid credentials`() = runTest {
        val dataSource = dataSource(
            HttpStatusCode.BadRequest,
            """{"code":400,"error_code":"invalid_credentials","msg":"Invalid login credentials"}""",
        )

        val error = assertFailsWith<AuthException> { dataSource.signIn("a@b.de", "falsch") }

        assertEquals(AuthError.INVALID_CREDENTIALS, error.error)
    }

    @Test
    fun `an unconfirmed email maps to email not confirmed`() = runTest {
        val dataSource = dataSource(HttpStatusCode.BadRequest, """{"error_code":"email_not_confirmed","msg":"Email not confirmed"}""")

        assertEquals(AuthError.EMAIL_NOT_CONFIRMED, assertFailsWith<AuthException> { dataSource.signIn("a@b.de", "x") }.error)
    }

    @Test
    fun `an error without a known code maps to unknown`() = runTest {
        val dataSource = dataSource(HttpStatusCode.InternalServerError, "not json")

        assertEquals(AuthError.UNKNOWN, assertFailsWith<AuthException> { dataSource.signIn("a@b.de", "x") }.error)
    }

    @Test
    fun `sign up returns the session when the project signs users in right away`() = runTest {
        val token = dataSource(HttpStatusCode.OK, sessionBody).signUp("a@b.de", "geheim")

        assertEquals("/auth/v1/signup", requests.single().url.encodedPath)
        assertEquals("access", token?.accessToken)
    }

    @Test
    fun `sign up returns null when the email address has to be confirmed first`() = runTest {
        val token = dataSource(HttpStatusCode.OK, """{"id":"user-1","email":"a@b.de","confirmation_sent_at":"2026-12-22T10:00:00Z"}""")
            .signUp("a@b.de", "geheim")

        assertNull(token)
    }

    @Test
    fun `sign up with a registered email fails with email taken`() = runTest {
        val dataSource = dataSource(HttpStatusCode.UnprocessableEntity, """{"error_code":"user_already_exists","msg":"User already registered"}""")

        assertEquals(AuthError.EMAIL_TAKEN, assertFailsWith<AuthException> { dataSource.signUp("a@b.de", "geheim") }.error)
    }

    @Test
    fun `sign up with a weak password fails with weak password`() = runTest {
        val dataSource = dataSource(HttpStatusCode.UnprocessableEntity, """{"error_code":"weak_password","msg":"Password should be at least 6 characters"}""")

        assertEquals(AuthError.WEAK_PASSWORD, assertFailsWith<AuthException> { dataSource.signUp("a@b.de", "123") }.error)
    }

    @Test
    fun `sign out revokes only this device with the access token`() = runTest {
        dataSource(HttpStatusCode.NoContent, "").signOut("access")

        val request = requests.single()
        assertEquals("/auth/v1/logout", request.url.encodedPath)
        assertEquals("scope=local", request.url.encodedQuery)
        assertEquals("Bearer access", request.headers[HttpHeaders.Authorization])
        assertTrue(request.method == HttpMethod.Post)
    }
}
