package com.pisa.app.feature.question.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Single

/**
 * An answer as stored in the backend's `answers` table. [updatedAt] is an ISO-8601 timestamp set by
 * the client when the answer was written; the backend keeps the newest one per user and question.
 */
@Serializable
data class AnswerRemoteDto(
    @SerialName("user_id") val userId: String,
    @SerialName("question_number") val questionNumber: Int,
    val text: String,
    @SerialName("updated_at") val updatedAt: String,
)

/** The signed-in user's answers in the backend (Supabase REST; row level security limits it to their own). */
interface AnswerRemoteDataSource {
    /** Inserts the answers or updates the existing ones; the backend ignores versions older than its own. */
    suspend fun push(answers: List<AnswerRemoteDto>)

    /** The user's answers ordered by question number, at most [limit] rows, skipping the first [offset]. */
    suspend fun fetch(offset: Int, limit: Int): List<AnswerRemoteDto>
}

@Single
class KtorAnswerRemoteDataSource(
    private val client: HttpClient,
) : AnswerRemoteDataSource {

    override suspend fun push(answers: List<AnswerRemoteDto>) {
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
            parameter("select", "user_id,question_number,text,updated_at")
            parameter("order", "question_number.asc")
            parameter("offset", offset)
            parameter("limit", limit)
        }.body()
}
