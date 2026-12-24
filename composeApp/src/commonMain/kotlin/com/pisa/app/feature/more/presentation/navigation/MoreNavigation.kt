package com.pisa.app.feature.more.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.pisa.app.feature.more.presentation.MoreScreen
import kotlinx.serialization.Serializable

/** Nested graph of the "More" tab: the [MoreRoute] overview plus the screens it opens. */
@Serializable
data object MoreGraphRoute

@Serializable
data object MoreRoute

/**
 * Adds the "More" tab to the app's nav graph.
 *
 * @param accountContent the account card shown at the top, e.g. the auth feature's `AccountSection`.
 * @param extraContent further cards below it (e.g. the moderation entry); provided by the app shell because
 *   features don't use each other's UI directly.
 * @param destinations the screens those cards open, so they belong to this tab and share its back stack.
 */
fun NavGraphBuilder.moreGraph(
    accountContent: @Composable () -> Unit,
    extraContent: @Composable () -> Unit = {},
    destinations: NavGraphBuilder.() -> Unit = {},
) {
    navigation<MoreGraphRoute>(startDestination = MoreRoute) {
        composable<MoreRoute> {
            MoreScreen(accountContent = accountContent, extraContent = extraContent)
        }
        destinations()
    }
}
