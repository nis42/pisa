package com.pisa.app.feature.moderation.data.remote

import com.pisa.app.feature.moderation.domain.entity.AnswerChangedException
import com.pisa.app.feature.moderation.domain.entity.NotAModeratorException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Single

/** A row of the backend function `moderation_queue`. [updatedAt] is passed back unchanged to decide. */
@Serializable
data class ModerationItemRemoteDto(
    @SerialName("author_id") val authorId: String,
    @SerialName("author_name") val authorName: String? = null,
    @SerialName("question_number") val questionNumber: Int,
    val text: String,
    val status: String,
    @SerialName("published_text") val publishedText: String? = null,
    @SerialName("reported_hidden") val reportedHidden: Boolean = false,
    @SerialName("report_count") val reportCount: Int = 0,
    @SerialName("report_reasons") val reportReasons: List<String> = emptyList(),
    @SerialName("report_comments") val reportComments: List<String> = emptyList(),
    @SerialName("updated_at") val updatedAt: String,
)

/** Arguments of the backend function `review_answer`. [decision] is `publish` or `reject`. */
@Serializable
data class ReviewAnswerRemoteDto(
    @SerialName("p_author_id") val authorId: String,
    @SerialName("p_question_number") val questionNumber: Int,
    @SerialName("p_seen_updated_at") val seenUpdatedAt: String,
    @SerialName("p_decision") val decision: String,
    @SerialName("p_reason") val reason: String?,
)

/** Arguments of the backend function `dismiss_reports`. */
@Serializable
data class DismissReportsRemoteDto(
    @SerialName("p_author_id") val authorId: String,
    @SerialName("p_question_number") val questionNumber: Int,
)

/**
 * The moderation functions of the backend (Supabase RPC). They check the role themselves; errors raised there
 * become [NotAModeratorException] and [AnswerChangedException].
 */
interface ModerationRemoteDataSource {
    suspend fun fetchQueue(): List<ModerationItemRemoteDto>

    suspend fun review(review: ReviewAnswerRemoteDto)

    suspend fun dismissReports(dismiss: DismissReportsRemoteDto)
}

@Single
class KtorModerationRemoteDataSource(
    private val client: HttpClient,
) : ModerationRemoteDataSource {

    override suspend fun fetchQueue(): List<ModerationItemRemoteDto> = mapErrors {
        client.get("rest/v1/rpc/moderation_queue") { expectSuccess = true }.body()
    }

    override suspend fun review(review: ReviewAnswerRemoteDto) = mapErrors {
        client.post("rest/v1/rpc/review_answer") {
            expectSuccess = true
            contentType(ContentType.Application.Json)
            setBody(review)
        }
        Unit
    }

    override suspend fun dismissReports(dismiss: DismissReportsRemoteDto) = mapErrors {
        client.post("rest/v1/rpc/dismiss_reports") {
            expectSuccess = true
            contentType(ContentType.Application.Json)
            setBody(dismiss)
        }
        Unit
    }

    /** The functions raise fixed messages (SQLSTATE P0001, HTTP 400); turn the known ones into domain errors. */
    private suspend fun <T> mapErrors(block: suspend () -> T): T = try {
        block()
    } catch (e: ClientRequestException) {
        val body = e.response.bodyAsText()
        when {
            "not_a_moderator" in body -> throw NotAModeratorException()
            "answer_changed" in body -> throw AnswerChangedException()
            else -> throw e
        }
    }
}
