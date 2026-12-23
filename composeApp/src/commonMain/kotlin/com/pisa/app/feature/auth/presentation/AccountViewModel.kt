package com.pisa.app.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pisa.app.feature.auth.domain.entity.AuthError
import com.pisa.app.feature.auth.domain.entity.AuthException
import com.pisa.app.feature.auth.domain.entity.SignUpResult
import com.pisa.app.feature.auth.domain.usecase.ObserveUserUseCase
import com.pisa.app.feature.auth.domain.usecase.SignInUseCase
import com.pisa.app.feature.auth.domain.usecase.SignOutUseCase
import com.pisa.app.feature.auth.domain.usecase.SignUpUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Sign-in, sign-up and sign-out of the user account. */
@KoinViewModel
class AccountViewModel(
    observeUser: ObserveUserUseCase,
    private val signIn: SignInUseCase,
    private val signUp: SignUpUseCase,
    private val signOut: SignOutUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountUiState())
    val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeUser().collect { user ->
                _uiState.update {
                    if (user == null) {
                        it.copy(isSignedIn = false, userEmail = null)
                    } else {
                        // Signed in: the form is done, don't keep the password around.
                        it.copy(
                            isSignedIn = true,
                            userEmail = user.email,
                            password = "",
                            error = null,
                            confirmationPending = false,
                        )
                    }
                }
            }
        }
    }

    fun onAction(action: AccountAction) {
        when (action) {
            is AccountAction.EmailChanged -> _uiState.update { it.copy(email = action.email, error = null) }
            is AccountAction.PasswordChanged -> _uiState.update { it.copy(password = action.password, error = null) }
            AccountAction.ToggleMode -> _uiState.update {
                it.copy(
                    mode = if (it.mode == AccountMode.SIGN_IN) AccountMode.SIGN_UP else AccountMode.SIGN_IN,
                    error = null,
                    confirmationPending = false,
                )
            }
            AccountAction.Submit -> submit()
            AccountAction.SignOut -> viewModelScope.launch { signOut() }
        }
    }

    private fun submit() {
        val state = _uiState.value
        if (state.isBusy) return
        if (state.email.isBlank() || state.password.isEmpty()) {
            _uiState.update { it.copy(error = AuthError.INVALID_INPUT) }
            return
        }
        _uiState.update { it.copy(isBusy = true, error = null, confirmationPending = false) }
        viewModelScope.launch {
            val failure: Throwable? = when (state.mode) {
                AccountMode.SIGN_IN -> signIn(state.email, state.password).exceptionOrNull()
                AccountMode.SIGN_UP -> {
                    val result = signUp(state.email, state.password)
                    if (result.getOrNull() == SignUpResult.CONFIRMATION_REQUIRED) {
                        _uiState.update { it.copy(confirmationPending = true, mode = AccountMode.SIGN_IN, password = "") }
                    }
                    result.exceptionOrNull()
                }
            }
            val error = failure?.let { (it as? AuthException)?.error ?: AuthError.UNKNOWN }
            _uiState.update { it.copy(isBusy = false, error = error) }
        }
    }
}
