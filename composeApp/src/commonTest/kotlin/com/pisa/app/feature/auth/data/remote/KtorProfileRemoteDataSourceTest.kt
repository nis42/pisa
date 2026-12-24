package com.pisa.app.feature.auth.data.remote

import com.pisa.app.core.config.AppConfig
import com.pisa.app.core.network.createHttpClient
import com.pisa.app.feature.auth.domain.entity.DisplayNameTakenException
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ResponseException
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

class KtorProfileRemoteDataSourceTest {

    private val config = AppConfig(apiBaseUrl = "https://example.supabase.co/", apiKey = "public-key")
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val requests = mutableListOf<HttpRequestData>()

    private fun dataSource(status: HttpStatusCode = HttpStatusCode.OK, body: String = "[]") = KtorProfileRemoteDataSource(
        createHttpClient(MockEngine { request -> requests += request; respond(body, status, json) }, config),
    )

    private val profile = ProfileRemoteDto(
        userId = "user-1",
        displayName = "Pilzfreund",
        publishAnswersByDefault = true,
        updatedAt = "2026-12-23T10:00:00.123Z",
    )

    @Test
    fun `push upserts the profile by user`() = runTest {
        dataSource(status = HttpStatusCode.Created, body = "").push(profile)

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/profiles", request.url.encodedPath)
        assertEquals("user_id", request.url.parameters["on_conflict"])
        assertEquals("resolution=merge-duplicates,return=minimal", request.headers["Prefer"])
        assertEquals(
            """[{"user_id":"user-1","display_name":"Pilzfreund","publish_answers_by_default":true,"updated_at":"2026-12-23T10:00:00.123Z"}]""",
            (request.body as TextContent).text,
        )
    }

    @Test
    fun `push sends a removed display name as null`() = runTest {
        dataSource(status = HttpStatusCode.Created, body = "").push(profile.copy(displayName = null))

        assertEquals(
            """[{"user_id":"user-1","display_name":null,"publish_answers_by_default":true,"updated_at":"2026-12-23T10:00:00.123Z"}]""",
            (requests.single().body as TextContent).text,
        )
    }

    @Test
    fun `a rejected push fails so the profile stays pending`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.BadRequest, body = """{"message":"check violation"}""")

        assertFailsWith<ResponseException> { dataSource.push(profile) }
    }

    @Test
    fun `a push conflicting with another users name fails as taken`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.Conflict, body = """{"code":"23505"}""")

        assertFailsWith<DisplayNameTakenException> { dataSource.push(profile) }
    }

    @Test
    fun `a push failing on the server is passed on`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.InternalServerError, body = """{"message":"down"}""")

        assertFailsWith<ResponseException> { dataSource.push(profile) }
    }

    @Test
    fun `fetch reads the profile of the user`() = runTest {
        val body = """[{"user_id":"user-1","display_name":"Pilzfreund","publish_answers_by_default":true,"updated_at":"2026-12-23T10:00:00.123Z"}]"""

        val result = dataSource(body = body).fetch("user-1")

        val request = requests.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/rest/v1/profiles", request.url.encodedPath)
        assertEquals("eq.user-1", request.url.parameters["user_id"])
        assertEquals("user_id,display_name,publish_answers_by_default,updated_at", request.url.parameters["select"])
        assertEquals(profile, result)
    }

    @Test
    fun `fetch is null when the user has no profile yet`() = runTest {
        assertNull(dataSource(body = "[]").fetch("user-1"))
    }
}
