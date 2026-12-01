package com.pisa.app.feature.learn.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.component.GlassBackground
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.core.designsystem.theme.PisaTheme
import com.pisa.app.resources.Res
import com.pisa.app.resources.ic_list
import com.pisa.app.resources.ic_quiz
import com.pisa.app.resources.learn_all_questions
import com.pisa.app.resources.learn_all_questions_description
import com.pisa.app.resources.learn_quizzes
import com.pisa.app.resources.learn_quizzes_description
import com.pisa.app.resources.learn_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Root of the "Lernen" tab: entry points to the learning areas. Where each entry leads is decided by
 * the app shell.
 *
 * @param onOpenAllQuestions opens the list of all questions.
 * @param onOpenQuizzes opens the quizzes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    onOpenAllQuestions: () -> Unit,
    onOpenQuizzes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(title = { Text(stringResource(Res.string.learn_title)) }, colors = glassTopAppBarColors())
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LearnEntry(
                icon = Res.drawable.ic_list,
                title = stringResource(Res.string.learn_all_questions),
                description = stringResource(Res.string.learn_all_questions_description),
                onClick = onOpenAllQuestions,
            )
            LearnEntry(
                icon = Res.drawable.ic_quiz,
                title = stringResource(Res.string.learn_quizzes),
                description = stringResource(Res.string.learn_quizzes_description),
                onClick = onOpenQuizzes,
            )
        }
    }
}

@Composable
private fun LearnEntry(
    icon: DrawableResource,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(widthDp = 400, heightDp = 600)
@Composable
private fun LearnScreenPreview() {
    PisaTheme {
        GlassBackground {
            LearnScreen(onOpenAllQuestions = {}, onOpenQuizzes = {})
        }
    }
}
