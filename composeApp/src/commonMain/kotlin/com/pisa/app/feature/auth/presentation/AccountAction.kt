package com.pisa.app.feature.auth.presentation

sealed interface AccountAction {
    data class EmailChanged(val email: String) : AccountAction
    data class PasswordChanged(val password: String) : AccountAction

    /** Switches between signing in and creating an account. */
    data object ToggleMode : AccountAction

    /** Signs in or up, depending on the mode. */
    data object Submit : AccountAction
    data object SignOut : AccountAction
}
