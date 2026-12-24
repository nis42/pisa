package com.pisa.app.feature.auth.data.remote

import io.ktor.client.HttpClient
import com.pisa.app.feature.auth.domain.entity.DisplayNameTakenException
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Single

/** A row of the backend's `profiles` table. [updatedAt] is ISO-8601, set by the client (last write wins). */
@Serializable
data class ProfileRemoteDto(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String?,
    @SerialName("publish_answers_by_default") val publishAnswersByDefault: Boolean,
    @SerialName("updated_at") val updatedAt: String,
)

/** The signed-in user's profile in the backend (Supabase REST; row level security limits it to their own). */
interface ProfileRemoteDataSource {
    /**
     * Inserts or updates the profile; the backend ignores a version older than its own. Fails with
     * [DisplayNameTakenException] if another user has the display name.
     */
    suspend fun push(profile: ProfileRemoteDto)

    /** The stored profile of [userId], or `null` if there is none yet. */
    suspend fun fetch(userId: String): ProfileRemoteDto?
}

@Single
class KtorProfileRemoteDataSource(
    private val client: HttpClient,
) : ProfileRemoteDataSource {

    override suspend fun push(profile: ProfileRemoteDto) {
        try {
            client.post("rest/v1/profiles") {
                expectSuccess = true
                parameter("on_conflict", "user_id")
                header("Prefer", "resolution=merge-duplicates,return=minimal")
                contentType(ContentType.Application.Json)
                setBody(listOf(profile))
            }
        } catch (e: ClientRequestException) {
            // The unique index on the display name (23505) surfaces as 409 Conflict.
            if (e.response.status == HttpStatusCode.Conflict) throw DisplayNameTakenException()
            throw e
        }
    }

    override suspend fun fetch(userId: String): ProfileRemoteDto? =
        client.get("rest/v1/profiles") {
            expectSuccess = true
            parameter("select", "user_id,display_name,publish_answers_by_default,updated_at")
            parameter("user_id", "eq.$userId")
        }.body<List<ProfileRemoteDto>>().firstOrNull()
}
