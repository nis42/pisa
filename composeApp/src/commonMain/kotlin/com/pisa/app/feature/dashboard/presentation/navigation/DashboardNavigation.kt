package com.pisa.app.feature.dashboard.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pisa.app.feature.dashboard.presentation.DashboardScreen
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

/** Adds the dashboard (start) tab to the app's nav graph. */
fun NavGraphBuilder.dashboardScreen(onStartQuiz: () -> Unit) {
    composable<DashboardRoute> {
        DashboardScreen(onStartQuiz = onStartQuiz)
    }
}
