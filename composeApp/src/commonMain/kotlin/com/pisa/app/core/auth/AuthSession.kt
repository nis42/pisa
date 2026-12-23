package com.pisa.app.core.auth

import kotlinx.serialization.Serializable

/** The signed-in user's Supabase session: tokens for API requests plus who the user is. */
@Serializable
data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String?,
)
