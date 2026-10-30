package com.pisa.app.feature.question.presentation.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.pisa.app.feature.question.presentation.QuestionDetailScreen
import com.pisa.app.feature.question.presentation.QuestionListRoot
import kotlinx.serialization.Serializable

/** Nested graph of the questions tab: list → detail. */
@Serializable
data object QuestionGraphRoute

@Serializable
data object QuestionListRoute

/** Only the question [number] is passed; the destination loads everything else itself. */
@Serializable
data class QuestionDetailRoute(val number: Int)

fun NavController.navigateToQuestionDetail(number: Int) {
    navigate(QuestionDetailRoute(number))
}

/**
 * Adds the questions tab to the app's nav graph.
 *
 * @param onOpenQuestion opens the detail of a question, e.g. [navigateToQuestionDetail].
 * @param onNavigateUp leaves the detail again, e.g. [NavController.navigateUp].
 */
fun NavGraphBuilder.questionGraph(
    onOpenQuestion: (number: Int) -> Unit,
    onNavigateUp: () -> Unit,
) {
    navigation<QuestionGraphRoute>(startDestination = QuestionListRoute) {
        composable<QuestionListRoute> {
            QuestionListRoot(onOpenQuestion = onOpenQuestion)
        }
        composable<QuestionDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<QuestionDetailRoute>()
            QuestionDetailScreen(number = route.number, onNavigateUp = onNavigateUp)
        }
    }
}
