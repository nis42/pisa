package com.pisa.app.feature.question.presentation

import com.pisa.app.core.sharedui.normalizeMarkdownText

/**
 * Immutable UI state exposed by [QuestionDetailViewModel].
 *
 * The answer being typed lives in the editor; [answer] is the last saved version (Markdown), so the
 * screen can tell whether there are unsaved changes. [isAnswerSynced] is false while the saved answer
 * has not reached the backend yet. [closeScreen] asks the screen to navigate up (after save-and-leave).
 * [loadFailed] means the question or answer could not be read; what was loaded before stays visible.
 * [isRefreshing] is true while the user's refresh runs; [refreshFailed] if it could not reach the backend
 * (the stored question and answer stay as they were).
 */
data class QuestionDetailUiState(
    val questionNumber: Int,
    val isLoading: Boolean = true,
    val question: QuestionUiModel? = null,
    val answer: String = "",
    val isAnswerSynced: Boolean = true,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val loadFailed: Boolean = false,
    val isRefreshing: Boolean = false,
    val refreshFailed: Boolean = false,
    val closeScreen: Boolean = false,
) {
    /** Loaded, but there is no question with [questionNumber]. */
    val isNotFound: Boolean get() = !isLoading && !loadFailed && question == null

    /** Whether [draftMarkdown] differs from the saved answer. Unknown, so false, until that is loaded. */
    fun hasUnsavedChanges(draftMarkdown: String): Boolean =
        !isLoading && normalizeMarkdownText(draftMarkdown) != normalizeMarkdownText(answer)
}
