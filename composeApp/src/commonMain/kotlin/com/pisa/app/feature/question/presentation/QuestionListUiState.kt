package com.pisa.app.feature.question.presentation

/**
 * Immutable UI state exposed by [QuestionListViewModel]. The questions themselves are paged and
 * come from [QuestionListViewModel.questions]; this state carries everything around them.
 *
 * Offline-first: stored questions stay visible while importing or after a failed import; [syncError]
 * is shown alongside them rather than replacing them.
 */
data class QuestionListUiState(
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
)
