package com.pisa.app.feature.quiz.presentation

import androidx.compose.runtime.Immutable
import com.pisa.app.feature.quiz.domain.entity.QuizRating

/** A quiz card as shown: question on the front, the stored [answer] (Markdown, `null` if none) on the back. */
data class QuizCardUiModel(
    val number: Int,
    val question: String,
    val points: Int,
    val answer: String?,
)

/** Immutable UI state exposed by [QuizViewModel]. */
sealed interface QuizUiState {
    data object Loading : QuizUiState

    /** The quiz could not be put together ([message] is `null` if the cause has none); [Retry][QuizAction.Restart] tries again. */
    data class Error(val message: String?) : QuizUiState

    /** There are no questions to ask yet. */
    data object Empty : QuizUiState

    /**
     * The quiz is running. [currentIndex] is the card on top of the stack, [isFlipped] whether its
     * answer side is shown, and [ratings] holds the user's judgement per question number.
     *
     * While [isEditing] the user edits their own answer on the top card, and the card can't be
     * flipped, swiped, rated or left; [isSaving] and [saveFailed] describe the save of that answer.
     */
    @Immutable
    data class InProgress(
        val cards: List<QuizCardUiModel>,
        val currentIndex: Int = 0,
        val isFlipped: Boolean = false,
        val ratings: Map<Int, QuizRating> = emptyMap(),
        val isEditing: Boolean = false,
        val isSaving: Boolean = false,
        val saveFailed: Boolean = false,
    ) : QuizUiState {
        val current: QuizCardUiModel get() = cards[currentIndex]
        val currentRating: QuizRating? get() = ratings[current.number]
        val hasPrevious: Boolean get() = currentIndex > 0
        val hasNext: Boolean get() = currentIndex < cards.lastIndex
    }

    /** Every card is rated; [counts] holds how many cards got each rating. */
    @Immutable
    data class Finished(
        val total: Int,
        val counts: Map<QuizRating, Int>,
    ) : QuizUiState
}
