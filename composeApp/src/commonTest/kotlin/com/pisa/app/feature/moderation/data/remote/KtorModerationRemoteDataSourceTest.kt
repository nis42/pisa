package com.pisa.app.feature.moderation.data.remote

import com.pisa.app.core.config.AppConfig
import com.pisa.app.core.network.createHttpClient
import com.pisa.app.feature.moderation.domain.entity.AnswerChangedException
import com.pisa.app.feature.moderation.domain.entity.NotAModeratorException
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

class KtorModerationRemoteDataSourceTest {

    private val config = AppConfig(apiBaseUrl = "https://example.supabase.co/", apiKey = "public-key")
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val requests = mutableListOf<HttpRequestData>()

    private fun dataSource(status: HttpStatusCode = HttpStatusCode.OK, body: String = "[]") =
        KtorModerationRemoteDataSource(
            createHttpClient(MockEngine { request -> requests += request; respond(body, status, json) }, config),
        )

    private val review = ReviewAnswerRemoteDto(
        authorId = "user-2",
        questionNumber = 3,
        seenUpdatedAt = "2026-12-24T10:00:00.123456+00:00",
        decision = "reject",
        reason = "Fachlich falsch",
    )

    private val notAModerator = """{"code":"P0001","message":"not_a_moderator"}"""
    private val answerChanged = """{"code":"P0001","message":"answer_changed"}"""

    @Test
    fun `fetchQueue calls the moderation_queue function and decodes the rows`() = runTest {
        val body = """
            [{"author_id":"user-2","author_name":"Pilzfreund","question_number":3,"text":"Neu","status":"in_review",
              "published_text":"Alt","reported_hidden":true,"report_count":2,"report_reasons":["spam","other"],
              "report_comments":["Werbung"],"updated_at":"2026-12-24T10:00:00.123456+00:00"}]
        """.trimIndent()

        val result = dataSource(body = body).fetchQueue()

        val request = requests.single()
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/rest/v1/rpc/moderation_queue", request.url.encodedPath)
        assertEquals(
            listOf(
                ModerationItemRemoteDto(
                    authorId = "user-2",
                    authorName = "Pilzfreund",
                    questionNumber = 3,
                    text = "Neu",
                    status = "in_review",
                    publishedText = "Alt",
                    reportedHidden = true,
                    reportCount = 2,
                    reportReasons = listOf("spam", "other"),
                    reportComments = listOf("Werbung"),
                    updatedAt = "2026-12-24T10:00:00.123456+00:00",
                ),
            ),
            result,
        )
    }

    @Test
    fun `fetchQueue fills in missing optional fields`() = runTest {
        val body = """[{"author_id":"user-2","question_number":3,"text":"T","status":"in_review","updated_at":"x"}]"""

        val item = dataSource(body = body).fetchQueue().single()

        assertEquals(null, item.authorName)
        assertEquals(0, item.reportCount)
        assertEquals(emptyList(), item.reportReasons)
    }

    @Test
    fun `review calls the review_answer function with its arguments`() = runTest {
        dataSource(status = HttpStatusCode.NoContent, body = "").review(review)

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/rpc/review_answer", request.url.encodedPath)
        assertEquals(
            """{"p_author_id":"user-2","p_question_number":3,"p_seen_updated_at":"2026-12-24T10:00:00.123456+00:00",""" +
                """"p_decision":"reject","p_reason":"Fachlich falsch"}""",
            (request.body as TextContent).text,
        )
    }

    @Test
    fun `review sends no reason as null when publishing`() = runTest {
        dataSource(status = HttpStatusCode.NoContent, body = "").review(review.copy(decision = "publish", reason = null))

        assertEquals(
            """{"p_author_id":"user-2","p_question_number":3,"p_seen_updated_at":"2026-12-24T10:00:00.123456+00:00",""" +
                """"p_decision":"publish","p_reason":null}""",
            (requests.single().body as TextContent).text,
        )
    }

    @Test
    fun `dismissReports calls the dismiss_reports function with its arguments`() = runTest {
        dataSource(status = HttpStatusCode.NoContent, body = "").dismissReports(DismissReportsRemoteDto("user-2", 3))

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/rpc/dismiss_reports", request.url.encodedPath)
        assertEquals("""{"p_author_id":"user-2","p_question_number":3}""", (request.body as TextContent).text)
    }

    @Test
    fun `a missing moderator role becomes NotAModeratorException on every call`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.BadRequest, body = notAModerator)

        assertFailsWith<NotAModeratorException> { dataSource.fetchQueue() }
        assertFailsWith<NotAModeratorException> { dataSource.review(review) }
        assertFailsWith<NotAModeratorException> { dataSource.dismissReports(DismissReportsRemoteDto("user-2", 3)) }
    }

    @Test
    fun `a changed answer becomes AnswerChangedException`() = runTest {
        val dataSource = dataSource(status = HttpStatusCode.BadRequest, body = answerChanged)

        assertFailsWith<AnswerChangedException> { dataSource.review(review) }
    }

    @Test
    fun `other errors are passed on`() = runTest {
        val badRequest = dataSource(status = HttpStatusCode.BadRequest, body = """{"message":"invalid input"}""")
        assertFailsWith<ResponseException> { badRequest.review(review) }

        val serverError = dataSource(status = HttpStatusCode.InternalServerError, body = """{"message":"down"}""")
        assertFailsWith<ResponseException> { serverError.fetchQueue() }
    }
}
