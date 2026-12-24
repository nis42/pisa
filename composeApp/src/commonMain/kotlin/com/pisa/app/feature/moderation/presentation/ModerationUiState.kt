package com.pisa.app.feature.moderation.presentation

import androidx.compose.runtime.Immutable
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.ReportReason

/**
 * An answer in the moderation queue as shown. [key] identifies it in actions. [currentlyOnline] is the version
 * others see right now, only set when it differs from [text] (a revision of a published answer).
 */
@Immutable
data class ModerationItemUiModel(
    val key: String,
    val questionNumber: Int,
    val questionText: String?,
    val authorName: String?,
    val text: String,
    val status: AnswerStatus,
    val currentlyOnline: String?,
    val isHiddenByReports: Boolean,
    val reportCount: Int,
    val reportReasons: List<ReportReason>,
    val reportComments: List<String>,
)

/** Why an action in the moderation screen failed. */
enum class ModerationError {
    /** The author changed the answer in the meantime; the queue was reloaded. */
    ANSWER_CHANGED,

    /** The user is not (or no longer) a moderator. */
    NOT_A_MODERATOR,

    /** No connection or another backend error. */
    FAILED,
}

/**
 * State of the moderation screen. Online only: [loadFailed] when the queue couldn't be loaded (nothing is
 * cached), [busyKeys] for items whose decision is being sent, [actionError] for a failed action until shown.
 */
@Immutable
data class ModerationUiState(
    val isLoading: Boolean = true,
    val items: List<ModerationItemUiModel> = emptyList(),
    val loadFailed: Boolean = false,
    val notAModerator: Boolean = false,
    val busyKeys: Set<String> = emptySet(),
    val actionError: ModerationError? = null,
)
