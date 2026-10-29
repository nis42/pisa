package com.pisa.app.feature.greeting.presentation

/** User-originated intents (the "I" in MVI) handled by [GreetingViewModel.onAction]. */
sealed interface GreetingAction {
    data object Retry : GreetingAction
    data class UpdateGreeting(val message: String) : GreetingAction
}
