package com.pisa.app.feature.question.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.pisa.app.feature.question.domain.entity.QuestionSearchQuery
import com.pisa.app.feature.question.domain.usecase.GetPagedQuestionsUseCase
import com.pisa.app.feature.question.domain.usecase.SyncAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@KoinViewModel
class QuestionListViewModel(
    getPagedQuestions: GetPagedQuestionsUseCase,
    private val syncQuestions: SyncQuestionsUseCase,
    private val syncAnswers: SyncAnswersUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuestionListUiState(isSyncing = true))
    val uiState: StateFlow<QuestionListUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow(QuestionSearchQuery(""))

    /**
     * Paged questions, kept outside [uiState]: [PagingData] is a stream, not a value, and must be
     * collected with `collectAsLazyPagingItems()`. Cached so loaded pages survive recomposition and
     * configuration changes. Filters questions in the data layer when the search query changes:
     * typing is debounced so not every keystroke starts a new query, while clearing the query applies
     * at once. Queries that differ only in surrounding whitespace match the same questions.
     */
    val questions: Flow<PagingData<QuestionUiModel>> = _searchQuery
        .debounce { query -> if (query.isBlank) Duration.ZERO else SEARCH_DEBOUNCE }
        .distinctUntilChangedBy { it.trimmed }
        .flatMapLatest { query ->
            getPagedQuestions(query)
                .map { page -> page.map { it.toUiModel() } }
        }
        .cachedIn(viewModelScope)

    init {
        sync()
    }

    fun onAction(action: QuestionListAction) {
        when (action) {
            QuestionListAction.Retry -> sync()
            is QuestionListAction.UpdateSearchQuery -> {
                _searchQuery.value = QuestionSearchQuery(action.query)
                _uiState.update { it.copy(searchQuery = action.query) }
            }
            is QuestionListAction.SetSearchActive -> {
                val newQuery = if (action.active) _uiState.value.searchQuery else ""
                _searchQuery.value = QuestionSearchQuery(newQuery)
                _uiState.update { it.copy(isSearchActive = action.active, searchQuery = newQuery) }
            }
        }
    }

    private fun sync() {
        // Failures are not shown here: an answer that did not sync is marked as pending where it is shown.
        viewModelScope.launch { syncAnswers() }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncError = null) }
            val error = syncQuestions().exceptionOrNull()
            _uiState.update {
                it.copy(isSyncing = false, syncError = error?.let { e -> e.message ?: "Unknown error" })
            }
        }
    }

    companion object {
        val SEARCH_DEBOUNCE: Duration = 300.milliseconds
    }
}
