package com.pisa.app.core.network

import com.pisa.app.core.auth.AuthSession
import com.pisa.app.core.auth.FakeSessionStore
import com.pisa.app.core.auth.fakeJwt
import com.pisa.app.core.config.AppConfig
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

class NetworkModuleTest {

    private val config = AppConfig(apiBaseUrl = "https://example.supabase.co/", apiKey = "public-key")
    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochSeconds(1_000_000)
    }
    private val json = headersOf(HttpHeaders.ContentType, "application/json")

    private val validToken = fakeJwt(exp = 1_000_000 + 3_600)
    private val expiredToken = fakeJwt(exp = 1_000_000 - 10)

    private fun session(token: String) =
        AuthSession(accessToken = token, refreshToken = "refresh-1", userId = "user-1", email = "a@b.de")

    private fun MockRequestHandleScope.ok(body: String = "[]") = respond(body, HttpStatusCode.OK, json)

    @Test
    fun `every request carries the api key and paths resolve against the base url`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val client = createHttpClient(MockEngine { requests += it; ok() }, config, FakeSessionStore(), clock)

        client.get("rest/v1/questions")

        assertEquals("https://example.supabase.co/rest/v1/questions", requests.single().url.toString())
        assertEquals("public-key", requests.single().headers["apikey"])
    }

    @Test
    fun `rest requests are sent with the access token of the signed-in user`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val client = createHttpClient(MockEngine { requests += it; ok() }, config, FakeSessionStore(session(validToken)), clock)

        client.get("rest/v1/answers")

        assertEquals("Bearer $validToken", requests.single().headers[HttpHeaders.Authorization])
    }

    @Test
    fun `rest requests without a session only carry the api key`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val client = createHttpClient(MockEngine { requests += it; ok() }, config, FakeSessionStore(), clock)

        client.get("rest/v1/questions")

        assertNull(requests.single().headers[HttpHeaders.Authorization])
    }

    @Test
    fun `auth requests never get the access token`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val client = createHttpClient(MockEngine { requests += it; ok() }, config, FakeSessionStore(session(validToken)), clock)

        client.get("auth/v1/settings")

        assertNull(requests.single().headers[HttpHeaders.Authorization])
    }

    @Test
    fun `an expired token is refreshed before the request and the new session is stored`() = runTest {
        // Given
        val requests = mutableListOf<HttpRequestData>()
        val store = FakeSessionStore(session(expiredToken))
        val engine = MockEngine { request ->
            requests += request
            if (request.url.encodedPath == "/auth/v1/token") {
                respond(
                    """{"access_token":"$validToken","refresh_token":"refresh-2","user":{"id":"user-1","email":"a@b.de"}}""",
                    HttpStatusCode.OK,
                    json,
                )
            } else {
                ok()
            }
        }
        val client = createHttpClient(engine, config, store, clock)

        // When
        client.get("rest/v1/answers")

        // Then
        val (refresh, rest) = requests
        assertEquals(HttpMethod.Post, refresh.method)
        assertEquals("grant_type=refresh_token", refresh.url.encodedQuery)
        assertEquals("Bearer $validToken", rest.headers[HttpHeaders.Authorization])
        assertEquals("refresh-2", store.session.value?.refreshToken)
    }

    @Test
    fun `a rejected refresh token signs the user out and the request goes out anonymously`() = runTest {
        // Given
        val requests = mutableListOf<HttpRequestData>()
        val store = FakeSessionStore(session(expiredToken))
        val engine = MockEngine { request ->
            requests += request
            if (request.url.encodedPath == "/auth/v1/token") {
                respond("""{"error_code":"refresh_token_not_found"}""", HttpStatusCode.BadRequest, json)
            } else {
                ok()
            }
        }
        val client = createHttpClient(engine, config, store, clock)

        // When
        client.get("rest/v1/answers")

        // Then
        assertNull(store.session.value)
        assertNull(requests.last().headers[HttpHeaders.Authorization])
    }
}
