package com.pisa.app.feature.question.presentation

/** User-originated intents handled by [QuestionDetailViewModel.onAction]. */
sealed interface QuestionDetailAction {
    /**
     * Stores [text] (Markdown) as the answer to the shown question. With [leaveAfterwards], the screen
     * is closed once the answer is saved; on failure it stays open and shows the error.
     */
    data class SaveAnswer(val text: String, val leaveAfterwards: Boolean = false) : QuestionDetailAction

    /** Pull the latest question and answer from the backend (pull-to-refresh or the reload button). */
    data object Refresh : QuestionDetailAction

    /** The screen has acted on [QuestionDetailUiState.closeScreen]. */
    data object CloseScreenHandled : QuestionDetailAction
}
