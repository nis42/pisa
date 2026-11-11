package com.pisa.app.feature.more.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.resources.Res
import com.pisa.app.resources.more_placeholder
import com.pisa.app.resources.more_title
import org.jetbrains.compose.resources.stringResource

/** Placeholder for the "More" tab (settings, info, …). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.more_title)) }, colors = glassTopAppBarColors()) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.more_placeholder))
        }
    }
}
