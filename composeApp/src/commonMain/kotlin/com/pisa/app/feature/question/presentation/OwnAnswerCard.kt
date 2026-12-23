package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.sharedui.MarkdownText
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.resources.Res
import com.pisa.app.resources.answer_edit
import com.pisa.app.resources.answer_label
import com.pisa.app.resources.answer_not_synced
import com.pisa.app.resources.answer_older_version_online
import com.pisa.app.resources.answer_rejection_reason
import com.pisa.app.resources.ic_edit
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The saved own answer, read-only, with its status badge, the rejection reason, a note when an older approved
 * version stays online, and the edit button.
 */
@Composable
internal fun OwnAnswerCard(
    state: QuestionDetailUiState,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.answer_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                AnswerStatusBadge(status = state.answerStatus)
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_edit),
                        contentDescription = stringResource(Res.string.answer_edit),
                    )
                }
            }
            Column(modifier = Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val reason = state.rejectionReason
                if (state.answerStatus == AnswerStatus.REJECTED && reason != null) {
                    Text(
                        text = stringResource(Res.string.answer_rejection_reason, reason),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (state.hasOlderPublishedVersion) StatusText(stringResource(Res.string.answer_older_version_online))
                MarkdownText(markdown = state.answer, style = MaterialTheme.typography.bodyLarge)
                if (!state.isAnswerSynced) StatusText(stringResource(Res.string.answer_not_synced))
            }
        }
    }
}
