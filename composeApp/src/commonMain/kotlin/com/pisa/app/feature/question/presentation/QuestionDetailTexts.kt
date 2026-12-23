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
import com.pisa.app.core.designsystem.theme.question
import com.pisa.app.resources.Res
import com.pisa.app.resources.answer_save_error
import com.pisa.app.resources.question_detail_load_error
import com.pisa.app.resources.question_detail_points
import com.pisa.app.resources.question_detail_refresh_error
import org.jetbrains.compose.resources.stringResource

/** The question with its points. */
@Composable
internal fun QuestionCard(question: QuestionUiModel, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PointsChip(text = stringResource(Res.string.question_detail_points, question.points))
            Text(text = question.text, style = MaterialTheme.typography.question)
        }
    }
}

/** Errors of the own answer and of loading, shown below it so cached content stays visible. */
@Composable
internal fun StatusErrors(state: QuestionDetailUiState) {
    if (state.saveFailed) ErrorText(stringResource(Res.string.answer_save_error))
    if (state.loadFailed) ErrorText(stringResource(Res.string.question_detail_load_error))
    if (state.refreshFailed) ErrorText(stringResource(Res.string.question_detail_refresh_error))
}

/** Secondary information, e.g. the sync state or what publishing needs. */
@Composable
internal fun StatusText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun ErrorText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}
