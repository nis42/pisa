package com.pisa.app.navigation

import com.pisa.app.feature.dashboard.presentation.navigation.DashboardRoute
import com.pisa.app.feature.more.presentation.navigation.MoreGraphRoute
import com.pisa.app.feature.learn.presentation.navigation.LearnGraphRoute
import com.pisa.app.resources.Res
import com.pisa.app.resources.ic_home
import com.pisa.app.resources.ic_more_horiz
import com.pisa.app.resources.ic_school
import com.pisa.app.resources.navigation_dashboard
import com.pisa.app.resources.navigation_learn
import com.pisa.app.resources.navigation_more
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** Entries of the bottom navigation bar, in display order. [route] is the root of the tab's graph. */
enum class TopLevelDestination(
    val route: Any,
    val label: StringResource,
    val icon: DrawableResource,
) {
    DASHBOARD(route = DashboardRoute, label = Res.string.navigation_dashboard, icon = Res.drawable.ic_home),
    LEARN(route = LearnGraphRoute, label = Res.string.navigation_learn, icon = Res.drawable.ic_school),
    MORE(route = MoreGraphRoute, label = Res.string.navigation_more, icon = Res.drawable.ic_more_horiz),
}
