package com.pisa.app.navigation

import com.pisa.app.feature.more.presentation.navigation.MoreRoute
import com.pisa.app.feature.question.presentation.navigation.QuestionGraphRoute
import com.pisa.app.resources.Res
import com.pisa.app.resources.ic_list
import com.pisa.app.resources.ic_more_horiz
import com.pisa.app.resources.navigation_more
import com.pisa.app.resources.navigation_questions
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** Entries of the bottom navigation bar, in display order. [route] is the root of the tab's graph. */
enum class TopLevelDestination(
    val route: Any,
    val label: StringResource,
    val icon: DrawableResource,
) {
    QUESTIONS(route = QuestionGraphRoute, label = Res.string.navigation_questions, icon = Res.drawable.ic_list),
    MORE(route = MoreRoute, label = Res.string.navigation_more, icon = Res.drawable.ic_more_horiz),
}
