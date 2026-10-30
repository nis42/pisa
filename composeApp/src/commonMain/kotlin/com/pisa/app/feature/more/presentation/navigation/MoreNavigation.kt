package com.pisa.app.feature.more.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pisa.app.feature.more.presentation.MoreScreen
import kotlinx.serialization.Serializable

@Serializable
data object MoreRoute

/** Adds the "More" tab to the app's nav graph. */
fun NavGraphBuilder.moreScreen() {
    composable<MoreRoute> {
        MoreScreen()
    }
}
