package com.pisa.app.feature.greeting.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pisa.app.feature.greeting.domain.usecase.ObserveGreetingUseCase
import com.pisa.app.feature.greeting.domain.usecase.SyncGreetingUseCase
import com.pisa.app.feature.greeting.domain.usecase.UpdateGreetingUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GreetingViewModel(
    observeGreeting: ObserveGreetingUseCase,
    private val syncGreeting: SyncGreetingUseCase,
    private val updateGreeting: UpdateGreetingUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GreetingUiState(isSyncing = true))
    val uiState: StateFlow<GreetingUiState> = _uiState.asStateFlow()

    init {
        observeGreeting()
            .onEach { greeting ->
                _uiState.update {
                    it.copy(message = greeting?.message, isPendingSync = greeting?.isSynced == false)
                }
            }
            .launchIn(viewModelScope)
        sync()
    }

    fun onAction(action: GreetingAction) {
        when (action) {
            GreetingAction.Retry -> sync()
            is GreetingAction.UpdateGreeting -> update(action.message)
        }
    }

    private fun sync() = runSync { syncGreeting() }

    private fun update(message: String) = runSync { updateGreeting(message) }

    private fun runSync(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncError = null) }
            val error = block().exceptionOrNull()
            _uiState.update {
                it.copy(isSyncing = false, syncError = error?.let { e -> e.message ?: "Unknown error" })
            }
        }
    }
}
