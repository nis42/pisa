package com.pisa.app.feature.dashboard.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.component.GlassBackground
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.core.designsystem.theme.PisaTheme
import com.pisa.app.resources.Res
import com.pisa.app.resources.dashboard_start_quiz
import com.pisa.app.resources.dashboard_title
import com.pisa.app.resources.dashboard_welcome_subtitle
import com.pisa.app.resources.dashboard_welcome_title
import org.jetbrains.compose.resources.stringResource

/**
 * Start screen: welcomes the user and offers to start a new quiz.
 *
 * @param onStartQuiz starts a new quiz; the app shell decides where that leads.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onStartQuiz: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(title = { Text(stringResource(Res.string.dashboard_title)) }, colors = glassTopAppBarColors())
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WelcomeCard()
            Button(onClick = onStartQuiz, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.dashboard_start_quiz))
            }
        }
    }
}

@Composable
private fun WelcomeCard(modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.dashboard_welcome_title),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.dashboard_welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(widthDp = 400, heightDp = 600)
@Composable
private fun DashboardScreenPreview() {
    PisaTheme {
        GlassBackground {
            DashboardScreen(onStartQuiz = {})
        }
    }
}
