package com.pisa.app.feature.auth.presentation

import androidx.compose.runtime.Immutable
import com.pisa.app.feature.auth.domain.entity.AuthError
import com.pisa.app.feature.auth.domain.entity.DisplayName

/** Whether the form signs in with an existing account or creates a new one. */
enum class AccountMode { SIGN_IN, SIGN_UP }

/** Why the profile could not be saved. */
enum class ProfileError { INVALID_DISPLAY_NAME, DISPLAY_NAME_TAKEN, DISPLAY_NAME_NEEDS_CONNECTION, SAVE_FAILED }

@Immutable
data class AccountUiState(
    /** `true` once the user is signed in; then [userEmail] and the profile are shown instead of the form. */
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val mode: AccountMode = AccountMode.SIGN_IN,
    val email: String = "",
    val password: String = "",
    val isBusy: Boolean = false,
    val error: AuthError? = null,
    /** Sign-up succeeded, but the email address must be confirmed before signing in. */
    val confirmationPending: Boolean = false,
    /** Profile form: what the user typed / chose. Starts from the saved profile. */
    val displayNameInput: String = "",
    val publishByDefaultInput: Boolean = false,
    /** The saved profile, to tell whether the form has changes. */
    val savedDisplayName: String? = null,
    val savedPublishByDefault: Boolean = false,
    /** False while the saved profile change has not reached the backend yet. */
    val isProfileSynced: Boolean = true,
    val isSavingProfile: Boolean = false,
    val profileError: ProfileError? = null,
) {
    /** Whether the profile form differs from the saved profile (names compared as they would be stored). */
    val hasProfileChanges: Boolean
        get() = DisplayName.normalize(displayNameInput) != savedDisplayName ||
            publishByDefaultInput != savedPublishByDefault
}
