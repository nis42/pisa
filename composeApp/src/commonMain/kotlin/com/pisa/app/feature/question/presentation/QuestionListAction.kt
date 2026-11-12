package com.pisa.app.feature.question.presentation

/** User-originated intents (the "I" in MVI) handled by [QuestionListViewModel.onAction]. */
sealed interface QuestionListAction {
    data object Retry : QuestionListAction
    data class UpdateSearchQuery(val query: String) : QuestionListAction
    data class SetSearchActive(val active: Boolean) : QuestionListAction
}
