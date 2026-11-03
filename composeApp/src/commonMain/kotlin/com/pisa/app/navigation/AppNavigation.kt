package com.pisa.app.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pisa.app.core.navigation.LeaveGuard
import com.pisa.app.feature.more.presentation.navigation.moreScreen
import com.pisa.app.feature.question.presentation.navigation.QuestionGraphRoute
import com.pisa.app.feature.question.presentation.navigation.navigateToQuestionDetail
import com.pisa.app.feature.question.presentation.navigation.questionGraph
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
    val leaveGuard = remember { LeaveGuard() }
    val currentDestination = navController.currentBackStackEntryAsState().value?.destination

    Scaffold(
        modifier = modifier,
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
            startDestination = QuestionGraphRoute,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            questionGraph(
                onOpenQuestion = navController::navigateToQuestionDetail,
                onNavigateUp = navController::navigateUp,
                leaveGuard = leaveGuard,
            )
            moreScreen()
        }
    }
}

@Composable
private fun AppNavigationBar(
    currentDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentDestination.isInTab(destination),
                onClick = { onSelect(destination) },
                icon = { Icon(painter = painterResource(destination.icon), contentDescription = null) },
                label = { Text(stringResource(destination.label)) },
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
