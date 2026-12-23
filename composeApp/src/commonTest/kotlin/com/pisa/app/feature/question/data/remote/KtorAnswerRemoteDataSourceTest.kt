package com.pisa.app.feature.question.data.remote

import com.pisa.app.core.config.AppConfig
import com.pisa.app.core.network.createHttpClient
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

class KtorAnswerRemoteDataSourceTest {

    private val config = AppConfig(apiBaseUrl = "https://example.supabase.co/", apiKey = "public-key")
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val requests = mutableListOf<HttpRequestData>()

    private fun dataSource(status: HttpStatusCode = HttpStatusCode.OK, body: String = "[]") = KtorAnswerRemoteDataSource(
        createHttpClient(MockEngine { request -> requests += request; respond(body, status, json) }, config),
    )

    private val answer = AnswerRemoteDto(
        userId = "user-1",
        questionNumber = 7,
        text = "Das **Myzel**",
        updatedAt = "2026-12-22T10:00:00.123Z",
    )

    @Test
    fun `push upserts the answers by user and question`() = runTest {
        dataSource(status = HttpStatusCode.Created, body = "").push(listOf(answer))

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/answers", request.url.encodedPath)
        assertEquals("user_id,question_number", request.url.parameters["on_conflict"])
        assertEquals("resolution=merge-duplicates,return=minimal", request.headers["Prefer"])
        assertEquals(
            """[{"user_id":"user-1","question_number":7,"text":"Das **Myzel**","updated_at":"2026-12-22T10:00:00.123Z"}]""",
            (request.body as TextContent).text,
        )
    }

    @Test
    fun `a rejected push fails so the answers stay pending`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.Forbidden, body = """{"message":"RLS"}""")

        assertFailsWith<ResponseException> { dataSource.push(listOf(answer)) }
    }

    @Test
    fun `fetch pages through the users answers ordered by question`() = runTest {
        val body = """[{"user_id":"user-1","question_number":7,"text":"Antwort","updated_at":"2026-12-22T10:00:00.123+00:00"}]"""

        val result = dataSource(body = body).fetch(offset = 500, limit = 500)

        val request = requests.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/rest/v1/answers", request.url.encodedPath)
        assertEquals("question_number.asc", request.url.parameters["order"])
        assertEquals("500", request.url.parameters["offset"])
        assertEquals("500", request.url.parameters["limit"])
        assertEquals(
            listOf(AnswerRemoteDto("user-1", 7, "Antwort", "2026-12-22T10:00:00.123+00:00")),
            result,
        )
    }
}
