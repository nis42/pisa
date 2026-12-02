package com.pisa.app.feature.quiz.presentation

import com.pisa.app.feature.quiz.domain.entity.QuizRating

/** User-originated intents handled by [QuizViewModel.onAction]. */
sealed interface QuizAction {
    /** Turns the top card over, between question and answer. */
    data object Flip : QuizAction

    data object Next : QuizAction

    data object Previous : QuizAction

    /** Judges the answer on the top card and moves on to the next card that is not rated yet. */
    data class Rate(val rating: QuizRating) : QuizAction

    /** Starts editing the user's own answer on the top card. */
    data object EditAnswer : QuizAction

    /** Stops editing without saving. */
    data object CancelEdit : QuizAction

    /** Saves [markdown] as the user's answer to the top card and stops editing once it is stored. */
    data class SaveAnswer(val markdown: String) : QuizAction

    /** Starts a new quiz with newly picked questions (also the retry after an error). */
    data object Restart : QuizAction
}
