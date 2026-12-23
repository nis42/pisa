package com.pisa.app.feature.auth.presentation

import androidx.compose.runtime.Immutable
import com.pisa.app.feature.auth.domain.entity.AuthError

/** Whether the form signs in with an existing account or creates a new one. */
enum class AccountMode { SIGN_IN, SIGN_UP }

@Immutable
data class AccountUiState(
    /** `true` once the user is signed in; then [userEmail] is shown instead of the form. */
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val mode: AccountMode = AccountMode.SIGN_IN,
    val email: String = "",
    val password: String = "",
    val isBusy: Boolean = false,
    val error: AuthError? = null,
    /** Sign-up succeeded, but the email address must be confirmed before signing in. */
    val confirmationPending: Boolean = false,
)
