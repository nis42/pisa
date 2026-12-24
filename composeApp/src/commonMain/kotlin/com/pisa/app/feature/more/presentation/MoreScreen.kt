package com.pisa.app.feature.more.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.resources.Res
import com.pisa.app.resources.more_title
import org.jetbrains.compose.resources.stringResource

/**
 * The "More" tab (account, settings, info, …).
 *
 * @param accountContent the account card; provided by the app shell because features don't use each
 *   other's UI directly.
 * @param extraContent further cards below the account card (e.g. moderation for moderators).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    modifier: Modifier = Modifier,
    accountContent: @Composable () -> Unit = {},
    extraContent: @Composable () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.more_title)) }, colors = glassTopAppBarColors()) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            accountContent()
            extraContent()
        }
    }
}
