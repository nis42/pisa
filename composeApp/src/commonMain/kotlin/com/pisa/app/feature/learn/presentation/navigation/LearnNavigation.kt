package com.pisa.app.feature.learn.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.pisa.app.feature.learn.presentation.LearnScreen
import kotlinx.serialization.Serializable

/** Nested graph of the "Lernen" tab: the [LearnRoute] overview plus the learning areas it opens. */
@Serializable
data object LearnGraphRoute

@Serializable
data object LearnRoute

/**
 * Adds the "Lernen" tab to the app's nav graph.
 *
 * @param onOpenAllQuestions opens the list of all questions.
 * @param onOpenQuizzes opens the quizzes.
 * @param areas adds the destinations the overview leads to (other features' graphs), so they belong
 * to this tab and share its back stack.
 */
fun NavGraphBuilder.learnGraph(
    onOpenAllQuestions: () -> Unit,
    onOpenQuizzes: () -> Unit,
    areas: NavGraphBuilder.() -> Unit,
) {
    navigation<LearnGraphRoute>(startDestination = LearnRoute) {
        composable<LearnRoute> {
            LearnScreen(onOpenAllQuestions = onOpenAllQuestions, onOpenQuizzes = onOpenQuizzes)
        }
        areas()
    }
}
