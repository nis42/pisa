package com.pisa.app.feature.auth.domain.entity

/** The signed-in user. */
data class User(
    val id: String,
    val email: String?,
)
