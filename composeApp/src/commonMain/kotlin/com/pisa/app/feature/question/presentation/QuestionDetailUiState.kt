package com.pisa.app.feature.question.presentation

import androidx.compose.runtime.Immutable
import com.pisa.app.core.sharedui.normalizeMarkdownText
import com.pisa.app.feature.question.domain.entity.AnswerStatus

/**
 * Immutable UI state exposed by [QuestionDetailViewModel].
 *
 * Own answer: [answer] is the last saved version (Markdown), [hasAnswer] whether one exists at all.
 * It is shown read-only with a badge for [answerStatus] (and [rejectionReason]; [hasOlderPublishedVersion]
 * if an approved version stays online while this one is reviewed) until [isEditing]; the text
 * being typed and the "publish" choice live in the screen's editor, so the screen can tell whether there are
 * unsaved changes. [isAnswerSynced] is false while the saved answer has not reached the backend yet.
 *
 * Publishing needs a signed-in user ([isSignedIn]) with a display name ([displayName]). [publishByDefault]
 * is the user's choice for new answers, the editor's initial "publish" value when there is no answer yet.
 *
 * [publishedAnswers] are other users' answers as last pulled; [publishedAnswersFailed] if the last pull
 * failed (the cached ones stay visible). Signed-in users can report them: [isReporting] while a report is sent,
 * [reportOutcome] once it is done, until the screen has shown it.
 *
 * [closeScreen] asks the screen to navigate up (after save-and-leave). [loadFailed] means the question or
 * answer could not be read; what was loaded before stays visible. [isRefreshing] is true while the user's
 * refresh runs; [refreshFailed] if the question could not be pulled.
 */
/** How reporting an answer ended. */
enum class ReportOutcome { SENT, LIMIT_REACHED, FAILED }

@Immutable
data class QuestionDetailUiState(
    val questionNumber: Int,
    val isLoading: Boolean = true,
    val question: QuestionUiModel? = null,
    val answer: String = "",
    val hasAnswer: Boolean = false,
    val answerStatus: AnswerStatus = AnswerStatus.PRIVATE,
    val rejectionReason: String? = null,
    val hasOlderPublishedVersion: Boolean = false,
    val isAnswerSynced: Boolean = true,
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val isSignedIn: Boolean = false,
    val displayName: String? = null,
    val publishByDefault: Boolean = false,
    val publishedAnswers: List<PublishedAnswerUiModel> = emptyList(),
    val publishedAnswersFailed: Boolean = false,
    val isReporting: Boolean = false,
    val reportOutcome: ReportOutcome? = null,
    val loadFailed: Boolean = false,
    val isRefreshing: Boolean = false,
    val refreshFailed: Boolean = false,
    val closeScreen: Boolean = false,
) {
    /** Loaded, but there is no question with [questionNumber]. */
    val isNotFound: Boolean get() = !isLoading && !loadFailed && question == null

    /** Publishing needs a display name. */
    val canPublish: Boolean get() = displayName != null

    /** The editor's initial "publish" value: the saved choice, or the user's default for a new answer. */
    val initialPublish: Boolean get() = if (hasAnswer) answerStatus.isSubmitted else publishByDefault && canPublish

    /**
     * Whether the editor's draft differs from the saved answer: the text ([draftMarkdown]) or the "publish"
     * choice ([draftPublish]). Only while editing; false until loaded.
     */
    fun hasUnsavedChanges(draftMarkdown: String, draftPublish: Boolean = initialPublish): Boolean =
        isEditing && !isLoading &&
            (normalizeMarkdownText(draftMarkdown) != normalizeMarkdownText(answer) || draftPublish != initialPublish)
}
