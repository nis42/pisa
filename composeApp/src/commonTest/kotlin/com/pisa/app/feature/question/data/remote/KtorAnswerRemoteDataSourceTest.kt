package com.pisa.app.feature.question.data.remote

import com.pisa.app.core.config.AppConfig
import com.pisa.app.core.network.createHttpClient
import com.pisa.app.feature.question.domain.entity.ReportLimitReachedException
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KtorAnswerRemoteDataSourceTest {

    private val config = AppConfig(apiBaseUrl = "https://example.supabase.co/", apiKey = "public-key")
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val requests = mutableListOf<HttpRequestData>()

    private fun dataSource(status: HttpStatusCode = HttpStatusCode.OK, body: String = "[]") = KtorAnswerRemoteDataSource(
        createHttpClient(MockEngine { request -> requests += request; respond(body, status, json) }, config),
    )

    private val answer = AnswerPushDto(
        userId = "user-1",
        questionNumber = 7,
        text = "Das **Myzel**",
        updatedAt = "2026-12-22T10:00:00.123Z",
    )

    @Test
    fun `push upserts the answers by user and question including the default status`() = runTest {
        dataSource(status = HttpStatusCode.Created, body = "").push(listOf(answer))

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/answers", request.url.encodedPath)
        assertEquals("user_id,question_number", request.url.parameters["on_conflict"])
        assertEquals("resolution=merge-duplicates,return=minimal", request.headers["Prefer"])
        assertEquals(
            """[{"user_id":"user-1","question_number":7,"text":"Das **Myzel**","updated_at":"2026-12-22T10:00:00.123Z","status":"private"}]""",
            (request.body as TextContent).text,
        )
    }

    @Test
    fun `push sends the status and never a rejection reason`() = runTest {
        dataSource(status = HttpStatusCode.Created, body = "").push(listOf(answer.copy(status = "in_review")))

        val body = (requests.single().body as TextContent).text
        assertTrue(body.contains(""""status":"in_review""""))
        assertFalse(body.contains("rejection_reason"))
        assertFalse(body.contains("published_text"))
    }

    @Test
    fun `a rejected push fails so the answers stay pending`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.Forbidden, body = """{"message":"RLS"}""")

        assertFailsWith<ResponseException> { dataSource.push(listOf(answer)) }
    }

    @Test
    fun `fetch pages through the users answers ordered by question`() = runTest {
        val body = """[{"user_id":"user-1","question_number":7,"text":"Antwort","updated_at":"2026-12-22T10:00:00.123+00:00","status":"rejected","rejection_reason":"Falsch","published_text":"Alt"}]"""

        val result = dataSource(body = body).fetch(offset = 500, limit = 500)

        val request = requests.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/rest/v1/answers", request.url.encodedPath)
        assertEquals(
            "user_id,question_number,text,updated_at,status,rejection_reason,published_text",
            request.url.parameters["select"],
        )
        assertEquals("question_number.asc", request.url.parameters["order"])
        assertEquals("500", request.url.parameters["offset"])
        assertEquals("500", request.url.parameters["limit"])
        assertEquals(
            listOf(
                AnswerRemoteDto(
                    "user-1",
                    7,
                    "Antwort",
                    "2026-12-22T10:00:00.123+00:00",
                    status = "rejected",
                    rejectionReason = "Falsch",
                    publishedText = "Alt",
                ),
            ),
            result,
        )
    }

    @Test
    fun `fetchPublished calls the published_answers function for the question`() = runTest {
        val body = """[{"author_id":"user-2","author_name":"Pilzfreund","text":"Antwort","updated_at":"2026-12-22T10:00:00+00:00"}]"""

        val result = dataSource(body = body).fetchPublished(questionNumber = 7)

        val request = requests.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/rest/v1/rpc/published_answers", request.url.encodedPath)
        assertEquals("7", request.url.parameters["p_question_number"])
        assertEquals(
            listOf(PublishedAnswerRemoteDto("user-2", "Pilzfreund", "Antwort", "2026-12-22T10:00:00+00:00")),
            result,
        )
    }

    private val report = AnswerReportRemoteDto(authorId = "user-2", questionNumber = 7, reason = "spam", comment = null)

    @Test
    fun `report inserts the report`() = runTest {
        dataSource(status = HttpStatusCode.Created, body = "").report(report.copy(comment = "Werbung"))

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/answer_reports", request.url.encodedPath)
        assertEquals("return=minimal", request.headers["Prefer"])
        assertEquals(
            """{"author_id":"user-2","question_number":7,"reason":"spam","comment":"Werbung"}""",
            (request.body as TextContent).text,
        )
    }

    @Test
    fun `report sends a missing comment as null`() = runTest {
        dataSource(status = HttpStatusCode.Created, body = "").report(report)

        assertTrue((requests.single().body as TextContent).text.contains(""""comment":null"""))
    }

    @Test
    fun `reporting the same answer again is not an error`() = runTest {
        dataSource(status = HttpStatusCode.Conflict, body = """{"code":"23505"}""").report(report)
    }

    @Test
    fun `reporting an answer that is no longer published is not an error`() = runTest {
        dataSource(status = HttpStatusCode.BadRequest, body = """{"code":"P0001","message":"answer_not_published"}""")
            .report(report)
    }

    @Test
    fun `report fails when the daily limit is reached`() = runTest {
        val dataSource = dataSource(
            status = HttpStatusCode.BadRequest,
            body = """{"code":"P0001","message":"report_limit_reached"}""",
        )

        assertFailsWith<ReportLimitReachedException> { dataSource.report(report) }
    }

    @Test
    fun `other report errors are passed on`() = runTest {
        val badRequest = dataSource(status = HttpStatusCode.BadRequest, body = """{"message":"check violation"}""")
        assertFailsWith<ResponseException> { badRequest.report(report) }

        val serverError = dataSource(status = HttpStatusCode.InternalServerError, body = """{"message":"down"}""")
        assertFailsWith<ResponseException> { serverError.report(report) }
    }

    @Test
    fun `fetchPublishedCounts calls the published_answer_counts function`() = runTest {
        val body = """[{"question_number":3,"answer_count":2},{"question_number":7,"answer_count":1}]"""

        val result = dataSource(body = body).fetchPublishedCounts()

        val request = requests.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/rest/v1/rpc/published_answer_counts", request.url.encodedPath)
        assertEquals(
            listOf(PublishedAnswerCountRemoteDto(3, 2), PublishedAnswerCountRemoteDto(7, 1)),
            result,
        )
    }

    @Test
    fun `a failing fetchPublishedCounts fails so the cached counts stay`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.InternalServerError, body = """{"message":"down"}""")

        assertFailsWith<ResponseException> { dataSource.fetchPublishedCounts() }
    }

    @Test
    fun `fetchPublished decodes the callers own report and leaves it null when absent`() = runTest {
        val body = """
            [{"author_id":"user-2","author_name":"A","text":"Gemeldet","updated_at":"2026-12-22T10:00:00+00:00",
              "my_report_reason":"spam","my_report_comment":"Werbung"},
             {"author_id":"user-3","author_name":"B","text":"Gemeldet ohne Kommentar","updated_at":"2026-12-22T10:00:00+00:00",
              "my_report_reason":"other","my_report_comment":null},
             {"author_id":"user-4","author_name":"C","text":"Nicht gemeldet","updated_at":"2026-12-22T10:00:00+00:00"}]
        """.trimIndent()

        val result = dataSource(body = body).fetchPublished(questionNumber = 7)

        assertEquals(listOf("spam", "other", null), result.map { it.myReportReason })
        assertEquals(listOf("Werbung", null, null), result.map { it.myReportComment })
    }

    @Test
    fun `a failing fetchPublished fails so the cached answers stay`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.InternalServerError, body = """{"message":"down"}""")

        assertFailsWith<ResponseException> { dataSource.fetchPublished(questionNumber = 7) }
    }
}
