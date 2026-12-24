package com.pisa.app.feature.question.data.remote

import io.ktor.client.HttpClient
import com.pisa.app.feature.question.domain.entity.ReportLimitReachedException
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Single

/**
 * An answer as read from the backend's `answers` table. [updatedAt] is an ISO-8601 timestamp set by the
 * client when the answer was written (or by the backend for a review); the newest one per user and question
 * wins. [status] is one of `private`, `in_review`, `rejected`, `published`; [rejectionReason] is set by a
 * reviewer for `rejected`. [publishedText] is the approved version others see (kept online while a revision
 * is reviewed).
 */
@Serializable
data class AnswerRemoteDto(
    @SerialName("user_id") val userId: String,
    @SerialName("question_number") val questionNumber: Int,
    val text: String,
    @SerialName("updated_at") val updatedAt: String,
    val status: String = "private",
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("published_text") val publishedText: String? = null,
)

/**
 * An answer as pushed by its author. Without the rejection reason and the published version, which only the
 * review may write (the backend rejects the whole request otherwise). [status] is always encoded, even for the default: the shared
 * JSON config skips defaults, and an upsert only updates the columns it receives, so making an answer private
 * again would never reach the backend.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class AnswerPushDto(
    @SerialName("user_id") val userId: String,
    @SerialName("question_number") val questionNumber: Int,
    val text: String,
    @SerialName("updated_at") val updatedAt: String,
    @EncodeDefault val status: String = "private",
)

/**
 * A report of another user's published answer, as inserted into the backend's `answer_reports` table. [reason] is
 * one of `inappropriate`, `wrong_or_dangerous`, `spam`, `other`.
 */
@Serializable
data class AnswerReportRemoteDto(
    @SerialName("author_id") val authorId: String,
    @SerialName("question_number") val questionNumber: Int,
    val reason: String,
    val comment: String?,
)

/** The number of published answers of a question, as returned by the backend function `published_answer_counts`. */
@Serializable
data class PublishedAnswerCountRemoteDto(
    @SerialName("question_number") val questionNumber: Int,
    @SerialName("answer_count") val answerCount: Int,
)

/**
 * Another user's published answer as returned by the backend function `published_answers`. [myReportReason] /
 * [myReportComment] are set if the caller reported it.
 */
@Serializable
data class PublishedAnswerRemoteDto(
    @SerialName("author_id") val authorId: String,
    @SerialName("author_name") val authorName: String,
    val text: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("my_report_reason") val myReportReason: String? = null,
    @SerialName("my_report_comment") val myReportComment: String? = null,
)

/**
 * Answers in the backend (Supabase REST). The `answers` table is limited to the signed-in user's own rows
 * by row level security; other users' published answers come from the `published_answers` function.
 */
interface AnswerRemoteDataSource {
    /**
     * Inserts the answers or updates the existing ones; the backend ignores versions older than its own and
     * applies the review rules to the status.
     */
    suspend fun push(answers: List<AnswerPushDto>)

    /** The user's answers ordered by question number, at most [limit] rows, skipping the first [offset]. */
    suspend fun fetch(offset: Int, limit: Int): List<AnswerRemoteDto>

    /** Other users' published answers to the question, newest first (works signed out, too). */
    suspend fun fetchPublished(questionNumber: Int): List<PublishedAnswerRemoteDto>

    /** How many published answers each question has; questions without any are left out. */
    suspend fun fetchPublishedCounts(): List<PublishedAnswerCountRemoteDto>

    /**
     * Reports another user's published answer. Reporting it again, or an answer that is already offline, is not
     * an error (nothing more to do; a repeated report keeps the first one). Fails with [ReportLimitReachedException]
     * after too many reports today.
     */
    suspend fun report(report: AnswerReportRemoteDto)
}

@Single
class KtorAnswerRemoteDataSource(
    private val client: HttpClient,
) : AnswerRemoteDataSource {

    override suspend fun push(answers: List<AnswerPushDto>) {
        client.post("rest/v1/answers") {
            expectSuccess = true
            parameter("on_conflict", "user_id,question_number")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(answers)
        }
    }

    override suspend fun fetch(offset: Int, limit: Int): List<AnswerRemoteDto> =
        client.get("rest/v1/answers") {
            expectSuccess = true
            parameter("select", "user_id,question_number,text,updated_at,status,rejection_reason,published_text")
            parameter("order", "question_number.asc")
            parameter("offset", offset)
            parameter("limit", limit)
        }.body()

    // A stable function, so PostgREST allows calling it with GET and the arguments as query parameters.
    override suspend fun fetchPublished(questionNumber: Int): List<PublishedAnswerRemoteDto> =
        client.get("rest/v1/rpc/published_answers") {
            expectSuccess = true
            parameter("p_question_number", questionNumber)
        }.body()

    override suspend fun fetchPublishedCounts(): List<PublishedAnswerCountRemoteDto> =
        client.get("rest/v1/rpc/published_answer_counts") {
            expectSuccess = true
        }.body()

    override suspend fun report(report: AnswerReportRemoteDto) {
        try {
            client.post("rest/v1/answer_reports") {
                expectSuccess = true
                header("Prefer", "return=minimal")
                contentType(ContentType.Application.Json)
                setBody(report)
            }
        } catch (e: ClientRequestException) {
            // The backend's check trigger raises fixed messages (SQLSTATE P0001, HTTP 400); a repeated report hits
            // the unique key (409).
            val body = e.response.bodyAsText()
            when {
                e.response.status == HttpStatusCode.Conflict -> return
                "answer_not_published" in body -> return
                "report_limit_reached" in body -> throw ReportLimitReachedException()
                else -> throw e
            }
        }
    }
}
