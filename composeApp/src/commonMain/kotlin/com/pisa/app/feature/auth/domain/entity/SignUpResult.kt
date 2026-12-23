package com.pisa.app.feature.auth.domain.entity

/** What a successful sign-up leads to. */
enum class SignUpResult {
    /** The account exists and the user is signed in. */
    SIGNED_IN,

    /** The account exists; the user must confirm the email address before signing in. */
    CONFIRMATION_REQUIRED,
}
