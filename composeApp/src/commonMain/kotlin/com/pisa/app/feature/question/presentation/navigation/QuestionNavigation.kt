package com.pisa.app.feature.question.presentation.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.pisa.app.core.navigation.LeaveGuard
import com.pisa.app.feature.question.presentation.QuestionDetailRoot
import com.pisa.app.feature.question.presentation.QuestionListRoot
import kotlinx.serialization.Serializable

/** Nested graph of the questions: list → detail. */
@Serializable
data object QuestionGraphRoute

@Serializable
data object QuestionListRoute

/** Only the question [number] is passed; the destination loads everything else itself. */
@Serializable
data class QuestionDetailRoute(val number: Int)

fun NavController.navigateToQuestionList() {
    navigate(QuestionGraphRoute)
}

fun NavController.navigateToQuestionDetail(number: Int) {
    navigate(QuestionDetailRoute(number))
}

/**
 * Adds the questions (list and detail) to the app's nav graph.
 *
 * @param onOpenQuestion opens the detail of a question, e.g. [navigateToQuestionDetail].
 * @param onNavigateUp leaves the list or the detail again, e.g. [NavController.navigateUp].
 * @param leaveGuard is what the app shell asks before it navigates away from the detail.
 */
fun NavGraphBuilder.questionGraph(
    onOpenQuestion: (number: Int) -> Unit,
    onNavigateUp: () -> Unit,
    leaveGuard: LeaveGuard,
) {
    navigation<QuestionGraphRoute>(startDestination = QuestionListRoute) {
        composable<QuestionListRoute> {
            QuestionListRoot(onOpenQuestion = onOpenQuestion, onNavigateUp = onNavigateUp)
        }
        // QuestionDetailViewModel reads the route (the question number) from its SavedStateHandle.
        composable<QuestionDetailRoute> {
            QuestionDetailRoot(onNavigateUp = onNavigateUp, leaveGuard = leaveGuard)
        }
    }
}
