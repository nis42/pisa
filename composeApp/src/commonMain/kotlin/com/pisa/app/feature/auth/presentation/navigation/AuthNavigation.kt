package com.pisa.app.feature.auth.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pisa.app.feature.auth.presentation.AccountRoot

/**
 * The account card (sign in / up / out). The auth feature has no screen of its own; the app shell
 * places this in the "More" tab.
 */
@Composable
fun AccountSection(modifier: Modifier = Modifier) {
    AccountRoot(modifier = modifier)
}
