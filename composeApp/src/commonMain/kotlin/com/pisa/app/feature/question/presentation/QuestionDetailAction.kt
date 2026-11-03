package com.pisa.app.feature.question.presentation

/** User-originated intents handled by [QuestionDetailViewModel.onAction]. */
sealed interface QuestionDetailAction {
    /**
     * Stores [text] (Markdown) as the answer to the shown question. With [leaveAfterwards], the screen
     * is closed once the answer is saved; on failure it stays open and shows the error.
     */
    data class SaveAnswer(val text: String, val leaveAfterwards: Boolean = false) : QuestionDetailAction

    /** The screen has acted on [QuestionDetailUiState.closeScreen]. */
    data object CloseScreenHandled : QuestionDetailAction
}
