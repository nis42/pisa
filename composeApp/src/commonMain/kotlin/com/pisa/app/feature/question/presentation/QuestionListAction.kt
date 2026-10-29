package com.pisa.app.feature.question.presentation

/** User-originated intents (the "I" in MVI) handled by [QuestionListViewModel.onAction]. */
sealed interface QuestionListAction {
    data object Retry : QuestionListAction
}
