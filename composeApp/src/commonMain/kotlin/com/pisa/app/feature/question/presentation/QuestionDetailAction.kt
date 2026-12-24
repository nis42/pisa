package com.pisa.app.feature.question.presentation

import com.pisa.app.feature.question.domain.entity.ReportReason

/** User-originated intents handled by [QuestionDetailViewModel.onAction]. */
sealed interface QuestionDetailAction {
    /** Opens the editor for the own answer (writes a new one if there is none yet). */
    data object StartEditing : QuestionDetailAction

    /** Leaves the editor without saving; the screen drops its draft. */
    data object CancelEditing : QuestionDetailAction

    /**
     * Stores [text] (Markdown) as the answer to the shown question, submitted for publication if [publish],
     * and leaves the editor. With [leaveAfterwards], the screen is closed once the answer is saved; on
     * failure it stays open in the editor and shows the error.
     */
    data class SaveAnswer(
        val text: String,
        val publish: Boolean = false,
        val leaveAfterwards: Boolean = false,
    ) : QuestionDetailAction

    /** Reports another user's published answer; it disappears for this user once the report is sent. */
    data class ReportAnswer(val authorId: String, val reason: ReportReason, val comment: String) : QuestionDetailAction

    /** The screen has shown [QuestionDetailUiState.reportOutcome]. */
    data object ReportOutcomeShown : QuestionDetailAction

    /** Pull the latest question, answers and published answers from the backend. */
    data object Refresh : QuestionDetailAction

    /** The screen has acted on [QuestionDetailUiState.closeScreen]. */
    data object CloseScreenHandled : QuestionDetailAction
}
