package com.pisa.app.feature.moderation.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pisa.app.feature.auth.domain.usecase.ObserveUserUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.KoinViewModel

/** Whether the signed-in user may moderate, for the entry in the "More" tab. */
@KoinViewModel
class ModerationEntryViewModel(observeUser: ObserveUserUseCase) : ViewModel() {
    val canModerate: StateFlow<Boolean> = observeUser()
        .map { it?.role?.canModerate == true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = false)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
