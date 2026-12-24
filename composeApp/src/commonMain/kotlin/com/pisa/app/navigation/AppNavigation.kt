package com.pisa.app.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.component.glass
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pisa.app.core.navigation.LeaveGuard
import com.pisa.app.feature.auth.presentation.navigation.AccountSection
import com.pisa.app.feature.auth.presentation.navigation.ProfileSyncEffect
import com.pisa.app.feature.dashboard.presentation.navigation.DashboardRoute
import com.pisa.app.feature.dashboard.presentation.navigation.dashboardScreen
import com.pisa.app.feature.learn.presentation.navigation.learnGraph
import com.pisa.app.feature.moderation.presentation.navigation.ModerationEntry
import com.pisa.app.feature.moderation.presentation.navigation.moderationScreen
import com.pisa.app.feature.moderation.presentation.navigation.navigateToModeration
import com.pisa.app.feature.more.presentation.navigation.moreGraph
import com.pisa.app.feature.question.presentation.navigation.AnswerSyncEffect
import com.pisa.app.feature.question.presentation.navigation.navigateToQuestionDetail
import com.pisa.app.feature.question.presentation.navigation.navigateToQuestionList
import com.pisa.app.feature.question.presentation.navigation.questionGraph
import com.pisa.app.feature.quiz.presentation.navigation.QuizRoute
import com.pisa.app.feature.quiz.presentation.navigation.navigateToQuiz
import com.pisa.app.feature.quiz.presentation.navigation.quizScreen
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * App shell: bottom navigation over the top-level tabs and the [NavHost] with every feature's graph.
 * Each tab keeps its own back stack; screens draw their own top app bar.
 */
@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    AnswerSyncEffect()
    ProfileSyncEffect()
    val leaveGuard = remember { LeaveGuard() }
    val currentDestination = navController.currentBackStackEntryAsState().value?.destination

    Scaffold(
        modifier = modifier,
        // The glass background from App() shows through every screen.
        containerColor = Color.Transparent,
        bottomBar = {
            AppNavigationBar(
                currentDestination = currentDestination,
                onSelect = { destination ->
                    leaveGuard.leave { navController.navigateToTopLevelDestination(destination) }
                },
            )
        },
        // Screens handle the status bar themselves; only the bottom bar's space is passed down.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DashboardRoute,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            dashboardScreen(onStartQuiz = navController::navigateToQuizInLearnTab)
            learnGraph(
                onOpenAllQuestions = navController::navigateToQuestionList,
                onOpenQuizzes = navController::navigateToQuiz,
            ) {
                questionGraph(
                    onOpenQuestion = navController::navigateToQuestionDetail,
                    onNavigateUp = navController::navigateUp,
                    leaveGuard = leaveGuard,
                )
                quizScreen(onNavigateUp = navController::navigateUp, leaveGuard = leaveGuard)
            }
            moreGraph(
                accountContent = { AccountSection() },
                extraContent = { ModerationEntry(onOpen = navController::navigateToModeration) },
            ) {
                moderationScreen(onNavigateUp = navController::navigateUp)
            }
        }
    }
}

@Composable
private fun AppNavigationBar(
    currentDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    val itemColors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer)
    NavigationBar(
        // Edge-to-edge glass bar, so no rounded corners.
        modifier = Modifier.glass(RectangleShape),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
    ) {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentDestination.isInTab(destination),
                onClick = { onSelect(destination) },
                icon = { Icon(painter = painterResource(destination.icon), contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
                colors = itemColors,
            )
        }
    }
}

/** True if this destination belongs to the graph of [tab], e.g. the question detail to the questions tab. */
private fun NavDestination?.isInTab(tab: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.route::class) } == true

/** Switches tabs like the Material guidelines describe: one entry per tab, each tab's back stack is restored. */
private fun NavHostController.navigateToTopLevelDestination(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Starts a new quiz from outside the "Lernen" tab: the quiz belongs to that tab, so switch to it first,
 * then open the quiz there. Back leads to the tab's own screens, not to where the quiz was started.
 * A quiz already open in the tab is replaced by the new one.
 */
private fun NavHostController.navigateToQuizInLearnTab() {
    navigateToTopLevelDestination(TopLevelDestination.LEARN)
    navigate(QuizRoute) {
        popUpTo<QuizRoute> { inclusive = true }
    }
}
