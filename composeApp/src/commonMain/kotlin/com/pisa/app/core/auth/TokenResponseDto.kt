package com.pisa.app.core.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Supabase Auth (GoTrue) response of `POST auth/v1/token`: a fresh session. */
@Serializable
data class TokenResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    val user: AuthUserDto,
)

@Serializable
data class AuthUserDto(
    val id: String,
    val email: String? = null,
)

internal fun TokenResponseDto.toSession(): AuthSession =
    AuthSession(accessToken = accessToken, refreshToken = refreshToken, userId = user.id, email = user.email)

@Serializable
internal data class RefreshRequestDto(
    @SerialName("refresh_token") val refreshToken: String,
)
