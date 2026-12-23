package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.sharedui.MarkdownText
import com.pisa.app.resources.Res
import com.pisa.app.resources.published_answers_empty
import com.pisa.app.resources.published_answers_error
import com.pisa.app.resources.published_answers_title
import org.jetbrains.compose.resources.stringResource

/** Other users' published answers; the error is shown next to the cached ones, not instead of them. */
@Composable
internal fun PublishedAnswersSection(
    answers: List<PublishedAnswerUiModel>,
    loadFailed: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(Res.string.published_answers_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (loadFailed) ErrorText(stringResource(Res.string.published_answers_error))
        if (answers.isEmpty()) {
            if (!loadFailed) {
                Text(
                    text = stringResource(Res.string.published_answers_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            answers.forEach { answer -> PublishedAnswerCard(answer) }
        }
    }
}

@Composable
private fun PublishedAnswerCard(answer: PublishedAnswerUiModel) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = answer.authorName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            MarkdownText(markdown = answer.text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
