package com.pisa.app.feature.moderation.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pisa.app.feature.moderation.domain.entity.AnswerChangedException
import com.pisa.app.feature.moderation.domain.entity.ModerationItem
import com.pisa.app.feature.moderation.domain.entity.NotAModeratorException
import com.pisa.app.feature.moderation.domain.usecase.DismissReportsUseCase
import com.pisa.app.feature.moderation.domain.usecase.GetModerationQueueUseCase
import com.pisa.app.feature.moderation.domain.usecase.PublishAnswerUseCase
import com.pisa.app.feature.moderation.domain.usecase.RejectAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.GetQuestionsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/**
 * The moderation queue: answers waiting for review and reported answers. Decisions go straight to the backend
 * (online only); a decided answer leaves the list.
 */
@KoinViewModel
class ModerationViewModel(
    private val getQueue: GetModerationQueueUseCase,
    private val getQuestions: GetQuestionsUseCase,
    private val publishAnswer: PublishAnswerUseCase,
    private val rejectAnswer: RejectAnswerUseCase,
    private val dismissReports: DismissReportsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModerationUiState())
    val uiState: StateFlow<ModerationUiState> = _uiState.asStateFlow()

    /** The loaded items by key, needed for decisions (the UI models don't carry the version). */
    private var itemsByKey: Map<String, ModerationItem> = emptyMap()

    init {
        load()
    }

    fun onAction(action: ModerationAction) {
        when (action) {
            ModerationAction.Refresh -> load()
            is ModerationAction.Publish -> decide(action.key) { publishAnswer(it) }
            is ModerationAction.Reject -> decide(action.key) { rejectAnswer(it, action.reason) }
            is ModerationAction.DismissReports -> decide(action.key) { dismissReports(it) }
            ModerationAction.ErrorShown -> _uiState.update { it.copy(actionError = null) }
        }
    }

    private fun load() {
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        viewModelScope.launch {
            val result = getQueue()
            val items = result.getOrNull()
            if (items == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadFailed = true,
                        notAModerator = result.exceptionOrNull() is NotAModeratorException,
                    )
                }
                return@launch
            }
            // The question texts come from the local catalog; missing ones just show the number.
            val questionTexts = getQuestions().catch { emit(emptyList()) }.firstOrNull().orEmpty()
                .associate { it.number to it.text }
            itemsByKey = items.associateBy { it.key }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    loadFailed = false,
                    notAModerator = false,
                    items = items.map { item -> item.toUiModel(questionTexts[item.questionNumber]) },
                )
            }
        }
    }

    /** Sends a decision; on success the item leaves the list. A changed answer reloads the queue. */
    private fun decide(key: String, decision: suspend (ModerationItem) -> Result<Unit>) {
        val item = itemsByKey[key] ?: return
        if (key in _uiState.value.busyKeys) return
        _uiState.update { it.copy(busyKeys = it.busyKeys + key, actionError = null) }
        viewModelScope.launch {
            val failure = decision(item).exceptionOrNull()
            _uiState.update { state ->
                state.copy(
                    busyKeys = state.busyKeys - key,
                    items = if (failure == null) state.items.filterNot { it.key == key } else state.items,
                    actionError = when (failure) {
                        null -> null
                        is AnswerChangedException -> ModerationError.ANSWER_CHANGED
                        is NotAModeratorException -> ModerationError.NOT_A_MODERATOR
                        else -> ModerationError.FAILED
                    },
                )
            }
            if (failure == null) itemsByKey = itemsByKey - key
            if (failure is AnswerChangedException) load()
        }
    }
}

private val ModerationItem.key: String get() = "$authorId/$questionNumber"

private fun ModerationItem.toUiModel(questionText: String?) = ModerationItemUiModel(
    key = key,
    questionNumber = questionNumber,
    questionText = questionText,
    authorName = authorName,
    text = text,
    status = status,
    currentlyOnline = publishedText?.takeIf { it != text },
    isHiddenByReports = isHiddenByReports,
    reportCount = reportCount,
    reportReasons = reportReasons,
    reportComments = reportComments,
)
