package com.pisa.app.feature.auth.data.remote

import com.pisa.app.core.auth.TokenResponseDto
import com.pisa.app.feature.auth.domain.entity.AuthError
import com.pisa.app.feature.auth.domain.entity.AuthException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import org.koin.core.annotation.Single

/** Supabase Auth (GoTrue) over HTTP. */
interface AuthRemoteDataSource {
    /** @throws AuthException if the server rejects the credentials. */
    suspend fun signIn(email: String, password: String): TokenResponseDto

    /** Returns the new session, or `null` if the email address has to be confirmed first. */
    suspend fun signUp(email: String, password: String): TokenResponseDto?

    /** Revokes the session of [accessToken] on the server. */
    suspend fun signOut(accessToken: String)
}

@Single
class KtorAuthRemoteDataSource(
    private val client: HttpClient,
) : AuthRemoteDataSource {

    override suspend fun signIn(email: String, password: String): TokenResponseDto =
        client.post("auth/v1/token") {
            parameter("grant_type", "password")
            contentType(ContentType.Application.Json)
            setBody(CredentialsDto(email = email, password = password))
        }.bodyOrThrow()

    override suspend fun signUp(email: String, password: String): TokenResponseDto? =
        client.post("auth/v1/signup") {
            contentType(ContentType.Application.Json)
            setBody(CredentialsDto(email = email, password = password))
        }.bodyOrThrow<SignUpResponseDto>().toTokenResponse()

    override suspend fun signOut(accessToken: String) {
        // scope=local revokes only this device's session.
        client.post("auth/v1/logout") {
            parameter("scope", "local")
            bearerAuth(accessToken)
        }
    }
}

private suspend inline fun <reified T> HttpResponse.bodyOrThrow(): T {
    if (status.isSuccess()) return body()
    val error = try {
        body<AuthErrorDto>()
    } catch (_: Exception) {
        AuthErrorDto()
    }
    throw AuthException(error = error.errorCode.toAuthError(), message = error.text)
}

/** Maps Supabase Auth's `error_code` to an [AuthError]. */
internal fun String?.toAuthError(): AuthError = when (this) {
    "invalid_credentials" -> AuthError.INVALID_CREDENTIALS
    "email_not_confirmed" -> AuthError.EMAIL_NOT_CONFIRMED
    "user_already_exists", "email_exists" -> AuthError.EMAIL_TAKEN
    "weak_password" -> AuthError.WEAK_PASSWORD
    "validation_failed", "email_address_invalid" -> AuthError.INVALID_INPUT
    "over_request_rate_limit", "over_email_send_rate_limit" -> AuthError.RATE_LIMITED
    else -> AuthError.UNKNOWN
}
