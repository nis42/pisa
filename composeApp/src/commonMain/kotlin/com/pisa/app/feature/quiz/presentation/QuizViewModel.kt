package com.pisa.app.feature.quiz.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pisa.app.core.sharedui.normalizeMarkdownText
import com.pisa.app.feature.question.domain.usecase.SaveAnswerUseCase
import com.pisa.app.feature.quiz.domain.entity.QuizCard
import com.pisa.app.feature.quiz.domain.entity.QuizRating
import com.pisa.app.feature.quiz.domain.usecase.StartQuizUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/**
 * Runs one quiz: the cards can be browsed back and forth and flipped; rating a card moves on to the
 * next card that is not rated yet, and the quiz is finished once every card is rated. Ratings live only
 * as long as the quiz. The user's own answer can be edited on the card and is saved like on the question
 * detail (locally first, then synced).
 */
@KoinViewModel
class QuizViewModel(
    private val startQuiz: StartQuizUseCase,
    private val saveAnswer: SaveAnswerUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<QuizUiState>(QuizUiState.Loading)
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var startJob: Job? = null

    /** Counts the quizzes started, so a save that ends after a restart doesn't touch the new quiz. */
    private var quizId = 0

    init {
        start()
    }

    fun onAction(action: QuizAction) {
        when (action) {
            QuizAction.Restart -> start()
            QuizAction.Flip -> updateUnlessEditing { it.copy(isFlipped = !it.isFlipped) }
            QuizAction.Next -> updateUnlessEditing { it.showCard(it.currentIndex + 1) }
            QuizAction.Previous -> updateUnlessEditing { it.showCard(it.currentIndex - 1) }
            is QuizAction.Rate -> _uiState.update { state ->
                if (state is QuizUiState.InProgress && !state.isEditing) state.rate(action.rating) else state
            }
            QuizAction.EditAnswer -> updateInProgress {
                if (it.isFlipped) it.copy(isEditing = true, saveFailed = false) else it
            }
            QuizAction.CancelEdit -> updateInProgress {
                if (it.isSaving) it else it.copy(isEditing = false, saveFailed = false)
            }
            is QuizAction.SaveAnswer -> save(action.markdown)
        }
    }

    private fun save(markdown: String) {
        val state = _uiState.value
        if (state !is QuizUiState.InProgress || !state.isEditing || state.isSaving) return
        val number = state.current.number
        val savingQuizId = quizId
        // Stored like on the question detail, so both show and compare the same text.
        val normalized = normalizeMarkdownText(markdown)
        _uiState.value = state.copy(isSaving = true, saveFailed = false)
        viewModelScope.launch {
            val saved = saveAnswer(number, normalized).isSuccess
            if (savingQuizId != quizId) return@launch
            updateInProgress { current ->
                if (saved) {
                    val answer = normalized.takeIf { it.isNotBlank() }
                    current.copy(
                        cards = current.cards.map { if (it.number == number) it.copy(answer = answer) else it },
                        isEditing = false,
                        isSaving = false,
                    )
                } else {
                    current.copy(isSaving = false, saveFailed = true)
                }
            }
        }
    }

    private fun start() {
        // A restart replaces a start that is still running, so the last request wins, not the slowest one.
        startJob?.cancel()
        quizId++
        _uiState.value = QuizUiState.Loading
        startJob = viewModelScope.launch {
            _uiState.value = startQuiz().fold(
                onSuccess = { cards ->
                    if (cards.isEmpty()) QuizUiState.Empty else QuizUiState.InProgress(cards.map { it.toUiModel() })
                },
                onFailure = { QuizUiState.Error(it.message) },
            )
        }
    }

    private fun updateInProgress(transform: (QuizUiState.InProgress) -> QuizUiState.InProgress) {
        _uiState.update { state -> if (state is QuizUiState.InProgress) transform(state) else state }
    }

    /** Like [updateInProgress], but ignored while the answer is edited, so no draft is lost. */
    private fun updateUnlessEditing(transform: (QuizUiState.InProgress) -> QuizUiState.InProgress) {
        updateInProgress { if (it.isEditing) it else transform(it) }
    }

    private fun QuizUiState.InProgress.showCard(index: Int): QuizUiState.InProgress =
        if (index in cards.indices && index != currentIndex) copy(currentIndex = index, isFlipped = false) else this

    private fun QuizUiState.InProgress.rate(rating: QuizRating): QuizUiState {
        val newRatings = ratings + (current.number to rating)
        val unrated = cards.indices.filter { cards[it].number !in newRatings }
        if (unrated.isEmpty()) {
            return QuizUiState.Finished(
                total = cards.size,
                counts = QuizRating.entries.associateWith { r -> newRatings.values.count { it == r } },
            )
        }
        // The next unrated card after this one; past the last card, the first one that was skipped.
        val next = unrated.firstOrNull { it > currentIndex } ?: unrated.first()
        return copy(ratings = newRatings, currentIndex = next, isFlipped = false)
    }
}

private fun QuizCard.toUiModel(): QuizCardUiModel = QuizCardUiModel(
    number = question.number,
    question = question.text,
    points = question.points,
    answer = answer,
)
