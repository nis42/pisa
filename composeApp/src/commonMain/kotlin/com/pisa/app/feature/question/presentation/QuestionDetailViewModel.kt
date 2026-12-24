package com.pisa.app.feature.question.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pisa.app.feature.auth.domain.usecase.ObserveProfileUseCase
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.ReportLimitReachedException
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.feature.question.domain.usecase.ObserveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.ObservePublishedAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveQuestionUseCase
import com.pisa.app.feature.question.domain.usecase.ReportAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.SaveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.SyncAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncPublishedAnswersUseCase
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

/**
 * Shows the question from the [QuestionDetailRoute], the user's own answer (read-only with its publication
 * status, or in the editor where it can be submitted for publication) and other users' published answers.
 */
@KoinViewModel
class QuestionDetailViewModel(
    savedStateHandle: SavedStateHandle,
    observeQuestion: ObserveQuestionUseCase,
    observeAnswer: ObserveAnswerUseCase,
    observeProfile: ObserveProfileUseCase,
    observePublishedAnswers: ObservePublishedAnswersUseCase,
    private val saveAnswer: SaveAnswerUseCase,
    private val syncQuestions: SyncQuestionsUseCase,
    private val syncAnswers: SyncAnswersUseCase,
    private val syncPublishedAnswers: SyncPublishedAnswersUseCase,
    private val reportAnswer: ReportAnswerUseCase,
) : ViewModel() {

    // Read directly because toRoute() needs an android.os.Bundle, which plain JVM unit tests don't have.
    private val questionNumber: Int = checkNotNull(savedStateHandle[QuestionDetailRoute::number.name])

    private val _uiState = MutableStateFlow(QuestionDetailUiState(questionNumber = questionNumber))
    val uiState: StateFlow<QuestionDetailUiState> = _uiState.asStateFlow()

    /** Saves run one after the other, in the order requested. */
    private val saveMutex = Mutex()
    private var runningSaves = 0

    init {
        viewModelScope.launch {
            combine(
                observeQuestion(questionNumber),
                observeAnswer(questionNumber),
                observeProfile(),
            ) { question, answer, profile ->
                Triple(question, answer, profile)
            }.catch {
                _uiState.update { it.copy(isLoading = false, loadFailed = true) }
            }.collect { (question, answer, profile) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        question = question?.toUiModel(),
                        answer = answer?.text.orEmpty(),
                        hasAnswer = answer != null,
                        answerStatus = answer?.status ?: AnswerStatus.PRIVATE,
                        rejectionReason = answer?.rejectionReason,
                        hasOlderPublishedVersion = answer?.hasOlderPublishedVersion ?: false,
                        isAnswerSynced = answer?.isSynced ?: true,
                        isSignedIn = profile != null,
                        displayName = profile?.displayName,
                        publishByDefault = profile?.publishAnswersByDefault ?: false,
                    )
                }
            }
        }
        viewModelScope.launch {
            observePublishedAnswers(questionNumber)
                .catch { _uiState.update { it.copy(publishedAnswersFailed = true) } }
                .collect { answers ->
                    _uiState.update { state -> state.copy(publishedAnswers = answers.map { it.toUiModel() }) }
                }
        }
        // Initial load: the screen shows the cached published answers right away and gets fresh ones.
        viewModelScope.launch { pullPublishedAnswers() }
    }

    fun onAction(action: QuestionDetailAction) {
        when (action) {
            QuestionDetailAction.StartEditing -> _uiState.update { it.copy(isEditing = true, saveFailed = false) }
            QuestionDetailAction.CancelEditing -> _uiState.update { it.copy(isEditing = false, saveFailed = false) }
            is QuestionDetailAction.SaveAnswer -> save(action.text, action.publish, action.leaveAfterwards)
            is QuestionDetailAction.ReportAnswer -> report(action.authorId, action.reason, action.comment)
            QuestionDetailAction.ReportOutcomeShown -> _uiState.update { it.copy(reportOutcome = null) }
            QuestionDetailAction.Refresh -> refresh()
            QuestionDetailAction.CloseScreenHandled -> _uiState.update { it.copy(closeScreen = false) }
        }
    }

    /**
     * Pulls the questions, the user's answers and the published answers from the backend. The screen observes
     * the local database, so new data shows up by itself once it is stored. A refresh that is already running
     * is not repeated. Only the question sync decides [QuestionDetailUiState.refreshFailed]: an answer that
     * can't be synced is already marked as pending, and published answers have their own error.
     */
    private fun refresh() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true, refreshFailed = false) }
        viewModelScope.launch {
            val questionsResult = syncQuestions()
            syncAnswers()
            pullPublishedAnswers()
            _uiState.update { it.copy(isRefreshing = false, refreshFailed = questionsResult.isFailure) }
        }
    }

    private fun report(authorId: String, reason: ReportReason, comment: String) {
        if (_uiState.value.isReporting) return
        _uiState.update { it.copy(isReporting = true, reportOutcome = null) }
        viewModelScope.launch {
            val failure = reportAnswer(questionNumber, authorId, reason, comment).exceptionOrNull()
            val outcome = when (failure) {
                null -> ReportOutcome.SENT
                is ReportLimitReachedException -> ReportOutcome.LIMIT_REACHED
                else -> ReportOutcome.FAILED
            }
            _uiState.update { it.copy(isReporting = false, reportOutcome = outcome) }
        }
    }

    private suspend fun pullPublishedAnswers() {
        val failed = syncPublishedAnswers(questionNumber).isFailure
        _uiState.update { it.copy(publishedAnswersFailed = failed) }
    }

    /**
     * Saves in [viewModelScope] and leaves the editor once saved. The screen must not navigate away before the
     * save finished (that would cancel it), so leaving afterwards is signalled through
     * [QuestionDetailUiState.closeScreen]. Saves run one after the other in the order requested, so the latest
     * text is the one that stays.
     */
    private fun save(text: String, publish: Boolean, leaveAfterwards: Boolean) {
        runningSaves++
        _uiState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val succeeded = saveMutex.withLock { saveAnswer(questionNumber, text, publish).isSuccess }
            runningSaves--
            _uiState.update {
                it.copy(
                    isSaving = runningSaves > 0,
                    saveFailed = !succeeded,
                    isEditing = it.isEditing && !succeeded,
                    closeScreen = it.closeScreen || (leaveAfterwards && succeeded),
                )
            }
        }
    }
}
