package com.pisa.app.feature.more.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pisa.app.feature.more.presentation.MoreScreen
import kotlinx.serialization.Serializable

@Serializable
data object MoreRoute

/**
 * Adds the "More" tab to the app's nav graph.
 *
 * @param accountContent the account card shown at the top, e.g. the auth feature's `AccountSection`.
 */
fun NavGraphBuilder.moreScreen(accountContent: @Composable () -> Unit) {
    composable<MoreRoute> {
        MoreScreen(accountContent = accountContent)
    }
}
