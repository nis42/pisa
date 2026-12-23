package com.pisa.app.feature.auth.domain.entity

/** Why signing in or up failed, in terms the UI can explain to the user. */
enum class AuthError {
    /** The email and password don't match an account. */
    INVALID_CREDENTIALS,

    /** The account exists, but its email address was not confirmed yet. */
    EMAIL_NOT_CONFIRMED,

    /** Sign-up with an email address that is already registered. */
    EMAIL_TAKEN,

    /** The password does not meet the server's requirements. */
    WEAK_PASSWORD,

    /** The email address or password is missing or malformed. */
    INVALID_INPUT,

    /** Too many attempts; try again later. */
    RATE_LIMITED,

    /** Anything else, typically no connection. */
    UNKNOWN,
}

/** Failure of an auth request with a known [error]. */
class AuthException(
    val error: AuthError,
    message: String? = null,
) : Exception(message ?: error.name)
