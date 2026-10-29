package com.pisa.app.feature.question.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.pisa.app.feature.question.domain.usecase.GetPagedQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class QuestionListViewModel(
    getPagedQuestions: GetPagedQuestionsUseCase,
    private val syncQuestions: SyncQuestionsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuestionListUiState(isSyncing = true))
    val uiState: StateFlow<QuestionListUiState> = _uiState.asStateFlow()

    /**
     * Paged questions, kept outside [uiState]: [PagingData] is a stream, not a value, and must be
     * collected with `collectAsLazyPagingItems()`. Cached so loaded pages survive recomposition and
     * configuration changes.
     */
    val questions: Flow<PagingData<QuestionUiModel>> = getPagedQuestions()
        .map { page -> page.map { it.toUiModel() } }
        .cachedIn(viewModelScope)

    init {
        sync()
    }

    fun onAction(action: QuestionListAction) {
        when (action) {
            QuestionListAction.Retry -> sync()
        }
    }

    private fun sync() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncError = null) }
            val error = syncQuestions().exceptionOrNull()
            _uiState.update {
                it.copy(isSyncing = false, syncError = error?.let { e -> e.message ?: "Unknown error" })
            }
        }
    }
}
