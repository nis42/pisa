package com.pisa.app.feature.quiz.presentation.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pisa.app.feature.quiz.presentation.QuizRoot
import kotlinx.serialization.Serializable

/** A new quiz: every visit picks new questions (the ViewModel is scoped to this entry). */
@Serializable
data object QuizRoute

fun NavController.navigateToQuiz() {
    navigate(QuizRoute)
}

/**
 * Adds the quiz to the app's nav graph.
 *
 * @param onNavigateUp leaves the quiz, e.g. [NavController.navigateUp].
 */
fun NavGraphBuilder.quizScreen(onNavigateUp: () -> Unit) {
    composable<QuizRoute> {
        QuizRoot(onNavigateUp = onNavigateUp)
    }
}
