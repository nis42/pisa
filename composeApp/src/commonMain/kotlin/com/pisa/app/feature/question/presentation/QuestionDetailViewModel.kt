package com.pisa.app.feature.question.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pisa.app.feature.question.domain.usecase.ObserveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveQuestionUseCase
import com.pisa.app.feature.question.domain.usecase.SaveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.SyncAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import com.pisa.app.feature.question.presentation.navigation.QuestionDetailRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.KoinViewModel

/** Shows the question from the [QuestionDetailRoute] and lets the user note an answer to it. */
@KoinViewModel
class QuestionDetailViewModel(
    savedStateHandle: SavedStateHandle,
    observeQuestion: ObserveQuestionUseCase,
    observeAnswer: ObserveAnswerUseCase,
    private val saveAnswer: SaveAnswerUseCase,
    private val syncQuestions: SyncQuestionsUseCase,
    private val syncAnswers: SyncAnswersUseCase,
) : ViewModel() {

    // Read directly because toRoute() needs an android.os.Bundle, which plain JVM unit tests don't have.
    private val questionNumber: Int = checkNotNull(savedStateHandle[QuestionDetailRoute::number.name])

    private val _uiState = MutableStateFlow(QuestionDetailUiState(questionNumber = questionNumber))
    val uiState: StateFlow<QuestionDetailUiState> = _uiState.asStateFlow()

    private val saveMutex = Mutex()
    private var runningSaves = 0

    init {
        viewModelScope.launch {
            combine(observeQuestion(questionNumber), observeAnswer(questionNumber)) { question, answer ->
                question to answer
            }.catch {
                _uiState.update { it.copy(isLoading = false, loadFailed = true) }
            }.collect { (question, answer) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        question = question?.toUiModel(),
                        answer = answer?.text.orEmpty(),
                        isAnswerSynced = answer?.isSynced ?: true,
                    )
                }
            }
        }
    }

    fun onAction(action: QuestionDetailAction) {
        when (action) {
            is QuestionDetailAction.SaveAnswer -> save(action.text, action.leaveAfterwards)
            QuestionDetailAction.Refresh -> refresh()
            QuestionDetailAction.CloseScreenHandled -> _uiState.update { it.copy(closeScreen = false) }
        }
    }

    /**
     * Pulls the questions and the user's answers from the backend. The screen observes the local database,
     * so new data shows up by itself once it is stored. A refresh that is already running is not repeated.
     * Only the question sync decides [QuestionDetailUiState.refreshFailed]: an answer that can't be synced
     * is already marked as pending where it is shown.
     */
    private fun refresh() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true, refreshFailed = false) }
        viewModelScope.launch {
            val questionsResult = syncQuestions()
            syncAnswers()
            _uiState.update { it.copy(isRefreshing = false, refreshFailed = questionsResult.isFailure) }
        }
    }

    /**
     * Saves in [viewModelScope]. The screen must not navigate away before the save finished (that would
     * cancel it), so leaving afterwards is signalled through [QuestionDetailUiState.closeScreen].
     * Saves run one after the other in the order requested, so the latest text is the one that stays.
     */
    private fun save(text: String, leaveAfterwards: Boolean) {
        runningSaves++
        _uiState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val succeeded = saveMutex.withLock { saveAnswer(questionNumber, text).isSuccess }
            runningSaves--
            _uiState.update {
                it.copy(
                    isSaving = runningSaves > 0,
                    saveFailed = !succeeded,
                    closeScreen = it.closeScreen || (leaveAfterwards && succeeded),
                )
            }
        }
    }
}
