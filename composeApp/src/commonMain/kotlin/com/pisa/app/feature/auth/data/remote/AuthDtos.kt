package com.pisa.app.feature.auth.data.remote

import com.pisa.app.core.auth.AuthUserDto
import com.pisa.app.core.auth.TokenResponseDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CredentialsDto(
    val email: String,
    val password: String,
)

/**
 * Response of `POST auth/v1/signup`: a full session if the project signs users in right away, or just
 * the (unconfirmed) user if the email address has to be confirmed first.
 */
@Serializable
data class SignUpResponseDto(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    val user: AuthUserDto? = null,
) {
    /** The session, or `null` if sign-up needs email confirmation first. */
    fun toTokenResponse(): TokenResponseDto? =
        if (accessToken != null && refreshToken != null && user != null) {
            TokenResponseDto(accessToken = accessToken, refreshToken = refreshToken, user = user)
        } else {
            null
        }
}

/** Error body of Supabase Auth; field names vary between endpoints, so all are optional. */
@Serializable
data class AuthErrorDto(
    @SerialName("error_code") val errorCode: String? = null,
    val msg: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
    val message: String? = null,
) {
    val text: String? get() = msg ?: errorDescription ?: message
}
