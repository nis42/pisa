package com.pisa.app.feature.moderation.presentation

/** User intents of the moderation screen, handled by [ModerationViewModel.onAction]. */
sealed interface ModerationAction {
    data object Refresh : ModerationAction

    /** Publishes the answer with [key] as shown. */
    data class Publish(val key: String) : ModerationAction

    /** Rejects the answer with [key] as shown; [reason] is shown to the author. */
    data class Reject(val key: String, val reason: String) : ModerationAction

    /** Removes the reports of the answer with [key] as unfounded. */
    data class DismissReports(val key: String) : ModerationAction

    /** The screen has shown [ModerationUiState.actionError]. */
    data object ErrorShown : ModerationAction
}
