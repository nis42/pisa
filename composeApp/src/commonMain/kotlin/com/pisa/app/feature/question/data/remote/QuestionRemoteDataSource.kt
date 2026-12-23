package com.pisa.app.feature.question.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Single

/** A question as stored in the backend's `questions` table (soft-deleted rows have [deleted] set). */
@Serializable
data class QuestionRemoteDto(
    val number: Int,
    val text: String,
    val points: Int,
    val deleted: Boolean,
    @SerialName("updated_at") val updatedAt: String,
)

/** Reads the question catalog from the backend (Supabase REST). Writing is done by admins elsewhere. */
interface QuestionRemoteDataSource {
    /**
     * Questions changed after [since] (an `updated_at` value; all questions if `null`), ordered by
     * `updated_at`, then number. Returns at most [limit] rows, skipping the first [offset].
     */
    suspend fun fetchChanges(since: String?, offset: Int, limit: Int): List<QuestionRemoteDto>
}

@Single
class KtorQuestionRemoteDataSource(
    private val client: HttpClient,
) : QuestionRemoteDataSource {

    override suspend fun fetchChanges(since: String?, offset: Int, limit: Int): List<QuestionRemoteDto> =
        client.get("rest/v1/questions") {
            expectSuccess = true
            parameter("select", "number,text,points,deleted,updated_at")
            if (since != null) parameter("updated_at", "gt.$since")
            parameter("order", "updated_at.asc,number.asc")
            parameter("offset", offset)
            parameter("limit", limit)
        }.body()
}
