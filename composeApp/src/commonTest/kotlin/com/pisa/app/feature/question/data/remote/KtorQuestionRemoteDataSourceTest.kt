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
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class KtorQuestionRemoteDataSourceTest {

    private val config = AppConfig(apiBaseUrl = "https://example.supabase.co/", apiKey = "public-key")
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val requests = mutableListOf<HttpRequestData>()

    private fun dataSource(status: HttpStatusCode = HttpStatusCode.OK, body: String = "[]") = KtorQuestionRemoteDataSource(
        createHttpClient(MockEngine { request -> requests += request; respond(body, status, json) }, config),
    )

    @Test
    fun `first pull asks for everything ordered by update time`() = runTest {
        dataSource().fetchChanges(since = null, offset = 0, limit = 500)

        val request = requests.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/rest/v1/questions", request.url.encodedPath)
        assertEquals("number,text,points,deleted,updated_at", request.url.parameters["select"])
        assertEquals("updated_at.asc,number.asc", request.url.parameters["order"])
        assertEquals("0", request.url.parameters["offset"])
        assertEquals("500", request.url.parameters["limit"])
        assertEquals(null, request.url.parameters["updated_at"])
        assertEquals("public-key", request.headers["apikey"])
    }

    @Test
    fun `later pulls only ask for rows changed after the cursor and encode the plus of the offset`() = runTest {
        dataSource().fetchChanges(since = "2026-12-22T21:13:21.536054+00:00", offset = 500, limit = 500)

        val request = requests.single()
        // Decoded value is what PostgREST sees; a raw `+` would arrive as a space and break the filter.
        assertEquals("gt.2026-12-22T21:13:21.536054+00:00", request.url.parameters["updated_at"])
        assertTrue(request.url.encodedQuery.contains("%2B00"))
        assertEquals("500", request.url.parameters["offset"])
    }

    @Test
    fun `parses questions including deleted ones`() = runTest {
        val body = """
            [
              {"number":1,"text":"Erste","points":3,"deleted":false,"updated_at":"2026-12-22T21:13:21.536054+00:00"},
              {"number":2,"text":"Zweite","points":1,"deleted":true,"updated_at":"2026-12-23T08:00:00+00:00"}
            ]
        """.trimIndent()

        val result = dataSource(body = body).fetchChanges(since = null, offset = 0, limit = 500)

        assertEquals(
            listOf(
                QuestionRemoteDto(1, "Erste", 3, deleted = false, updatedAt = "2026-12-22T21:13:21.536054+00:00"),
                QuestionRemoteDto(2, "Zweite", 1, deleted = true, updatedAt = "2026-12-23T08:00:00+00:00"),
            ),
            result,
        )
    }

    @Test
    fun `an error response fails instead of being parsed as questions`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.InternalServerError, body = """{"message":"boom"}""")

        assertFailsWith<ResponseException> { dataSource.fetchChanges(since = null, offset = 0, limit = 500) }
    }
}
