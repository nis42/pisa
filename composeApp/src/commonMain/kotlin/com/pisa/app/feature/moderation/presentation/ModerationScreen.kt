package com.pisa.app.feature.moderation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.core.sharedui.MarkdownText
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.resources.Res
import com.pisa.app.resources.answer_cancel
import com.pisa.app.resources.ic_arrow_back
import com.pisa.app.resources.ic_refresh
import com.pisa.app.resources.moderation_author_unknown
import com.pisa.app.resources.moderation_currently_online
import com.pisa.app.resources.moderation_dismiss
import com.pisa.app.resources.moderation_empty
import com.pisa.app.resources.moderation_error_changed
import com.pisa.app.resources.moderation_error_failed
import com.pisa.app.resources.moderation_error_not_moderator
import com.pisa.app.resources.moderation_hidden_by_reports
import com.pisa.app.resources.moderation_in_review
import com.pisa.app.resources.moderation_load_error
import com.pisa.app.resources.moderation_publish
import com.pisa.app.resources.moderation_question
import com.pisa.app.resources.moderation_reject
import com.pisa.app.resources.moderation_reject_reason
import com.pisa.app.resources.moderation_reject_title
import com.pisa.app.resources.moderation_report_comment
import com.pisa.app.resources.moderation_reported
import com.pisa.app.resources.moderation_title
import com.pisa.app.resources.navigation_back
import com.pisa.app.resources.question_detail_refresh
import com.pisa.app.resources.report_reason_inappropriate
import com.pisa.app.resources.report_reason_other
import com.pisa.app.resources.report_reason_spam
import com.pisa.app.resources.report_reason_wrong_or_dangerous
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Screen entry point: the only composable that knows the ViewModel. */
@Composable
fun ModerationRoot(
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ModerationViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ModerationScreen(state = state, onAction = viewModel::onAction, onNavigateUp = onNavigateUp, modifier = modifier)
}

/** The moderation queue: each answer with its reports and the decisions (publish, reject, dismiss reports). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModerationScreen(
    state: ModerationUiState,
    onAction: (ModerationAction) -> Unit,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var rejectingKey by rememberSaveable { mutableStateOf<String?>(null) }
    rejectingKey?.let { key ->
        RejectDialog(
            onReject = { reason ->
                rejectingKey = null
                onAction(ModerationAction.Reject(key, reason))
            },
            onDismiss = { rejectingKey = null },
        )
    }
    // Errors stay visible above the list until the next action; the ViewModel forgets them once shown.
    var shownError by remember { mutableStateOf<ModerationError?>(null) }
    LaunchedEffect(state.actionError) {
        state.actionError?.let {
            shownError = it
            onAction(ModerationAction.ErrorShown)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.moderation_title)) },
                colors = glassTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(painterResource(Res.drawable.ic_arrow_back), stringResource(Res.string.navigation_back))
                    }
                },
                actions = {
                    IconButton(onClick = { onAction(ModerationAction.Refresh) }, enabled = !state.isLoading) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(painterResource(Res.drawable.ic_refresh), stringResource(Res.string.question_detail_refresh))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                state.isLoading && state.items.isEmpty() ->
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                state.loadFailed -> Text(
                    text = stringResource(
                        if (state.notAModerator) Res.string.moderation_error_not_moderator else Res.string.moderation_load_error,
                    ),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    shownError?.let { error -> item { ErrorText(stringResource(error.message())) } }
                    if (state.items.isEmpty()) {
                        item { Text(stringResource(Res.string.moderation_empty), color = MaterialTheme.colorScheme.onBackground) }
                    }
                    items(state.items, key = { it.key }) { item ->
                        ModerationCard(
                            item = item,
                            isBusy = item.key in state.busyKeys,
                            onPublish = {
                                shownError = null
                                onAction(ModerationAction.Publish(item.key))
                            },
                            onReject = {
                                shownError = null
                                rejectingKey = item.key
                            },
                            onDismissReports = {
                                shownError = null
                                onAction(ModerationAction.DismissReports(item.key))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModerationCard(
    item: ModerationItemUiModel,
    isBusy: Boolean,
    onPublish: () -> Unit,
    onReject: () -> Unit,
    onDismissReports: () -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(Res.string.moderation_question, item.questionNumber) +
                    (item.questionText?.let { ": $it" } ?: ""),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = item.authorName ?: stringResource(Res.string.moderation_author_unknown),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
                if (item.status == AnswerStatus.IN_REVIEW) Pill(stringResource(Res.string.moderation_in_review))
                if (item.reportCount > 0) {
                    Pill(pluralStringResource(Res.plurals.moderation_reported, item.reportCount, item.reportCount), isWarning = true)
                }
                if (item.isHiddenByReports) Pill(stringResource(Res.string.moderation_hidden_by_reports), isWarning = true)
            }
            if (item.reportReasons.isNotEmpty()) {
                Text(
                    // map is inline, so the labels can be resolved here; joinToString's transform could not.
                    text = item.reportReasons.map { reasonLabel(it) }.joinToString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            item.reportComments.forEach { comment ->
                Text(
                    text = stringResource(Res.string.moderation_report_comment, comment),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MarkdownText(markdown = item.text, style = MaterialTheme.typography.bodyLarge)
            item.currentlyOnline?.let { online ->
                Text(
                    text = stringResource(Res.string.moderation_currently_online),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MarkdownText(
                    markdown = online,
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPublish, enabled = !isBusy) { Text(stringResource(Res.string.moderation_publish)) }
                OutlinedButton(onClick = onReject, enabled = !isBusy) { Text(stringResource(Res.string.moderation_reject)) }
                if (item.reportCount > 0) {
                    TextButton(onClick = onDismissReports, enabled = !isBusy) {
                        Text(stringResource(Res.string.moderation_dismiss))
                    }
                }
            }
        }
    }
}

@Composable
private fun reasonLabel(reason: ReportReason): String = stringResource(
    when (reason) {
        ReportReason.INAPPROPRIATE -> Res.string.report_reason_inappropriate
        ReportReason.WRONG_OR_DANGEROUS -> Res.string.report_reason_wrong_or_dangerous
        ReportReason.SPAM -> Res.string.report_reason_spam
        ReportReason.OTHER -> Res.string.report_reason_other
    },
)

@Composable
private fun Pill(text: String, isWarning: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (isWarning) colors.errorContainer else colors.tertiaryContainer,
        contentColor = if (isWarning) colors.onErrorContainer else colors.onTertiaryContainer,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

/** Asks for the reason of a rejection, which the author gets to see. */
@Composable
private fun RejectDialog(onReject: (String) -> Unit, onDismiss: () -> Unit) {
    var reason by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.moderation_reject_title)) },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(REASON_MAX_LENGTH) },
                label = { Text(stringResource(Res.string.moderation_reject_reason)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onReject(reason) }, enabled = reason.isNotBlank()) {
                Text(stringResource(Res.string.moderation_reject))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.answer_cancel)) } },
    )
}

@Composable
private fun ErrorText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

private fun ModerationError.message(): StringResource = when (this) {
    ModerationError.ANSWER_CHANGED -> Res.string.moderation_error_changed
    ModerationError.NOT_A_MODERATOR -> Res.string.moderation_error_not_moderator
    ModerationError.FAILED -> Res.string.moderation_error_failed
}

/** Same limit as the backend's `rejection_reason` column. */
private const val REASON_MAX_LENGTH = 1000
