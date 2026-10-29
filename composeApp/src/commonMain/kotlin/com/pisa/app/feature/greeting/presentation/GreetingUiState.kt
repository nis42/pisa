package com.pisa.app.feature.greeting.presentation

/**
 * Immutable UI state exposed by [GreetingViewModel] as a single `StateFlow`.
 *
 * Offline-first: [message] comes from the local database and stays visible while syncing or
 * after a failed sync; [syncError] is shown alongside it rather than replacing it.
 */
data class GreetingUiState(
    val message: String? = null,
    val isPendingSync: Boolean = false,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
)
