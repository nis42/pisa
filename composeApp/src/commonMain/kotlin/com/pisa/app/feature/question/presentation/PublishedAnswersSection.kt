package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.sharedui.MarkdownText
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.resources.Res
import com.pisa.app.resources.ic_flag
import com.pisa.app.resources.ic_more_horiz
import com.pisa.app.resources.published_answers_empty
import com.pisa.app.resources.published_answers_error
import com.pisa.app.resources.published_answers_title
import com.pisa.app.resources.report_answer
import com.pisa.app.resources.report_answer_menu
import com.pisa.app.resources.report_failed
import com.pisa.app.resources.report_limit_reached
import com.pisa.app.resources.report_marked
import com.pisa.app.resources.report_sent
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Other users' published answers; the error is shown next to the cached ones, not instead of them. With
 * [canReport] (signed in), each answer has a menu to report it ([onReport]); [reportOutcome] is shown once
 * and then confirmed with [onReportOutcomeShown].
 */
@Composable
internal fun PublishedAnswersSection(
    answers: List<PublishedAnswerUiModel>,
    loadFailed: Boolean,
    canReport: Boolean,
    isReporting: Boolean,
    reportOutcome: ReportOutcome?,
    onReport: (authorId: String, reason: ReportReason, comment: String) -> Unit,
    onReportOutcomeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The answer being reported, by author; saved so the dialog survives configuration changes.
    var reportingAuthorId by rememberSaveable { mutableStateOf<String?>(null) }
    reportingAuthorId?.let { authorId ->
        ReportAnswerDialog(
            isSending = isReporting,
            onReport = { reason, comment -> onReport(authorId, reason, comment) },
            onDismiss = { reportingAuthorId = null },
        )
    }
    // The answer whose report (by this user) is being looked at.
    var viewingReportOf by remember { mutableStateOf<PublishedAnswerUiModel?>(null) }
    viewingReportOf?.let { answer ->
        val reason = answer.myReportReason
        if (reason != null) {
            MyReportDialog(reason = reason, comment = answer.myReportComment, onDismiss = { viewingReportOf = null })
        }
    }
    // The outcome stays visible below the title; the dialog closes once the report is done.
    var shownOutcome by remember { mutableStateOf<ReportOutcome?>(null) }
    LaunchedEffect(reportOutcome) {
        if (reportOutcome != null) {
            shownOutcome = reportOutcome
            reportingAuthorId = null
            onReportOutcomeShown()
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(Res.string.published_answers_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 8.dp),
        )
        when (shownOutcome) {
            ReportOutcome.SENT -> StatusText(stringResource(Res.string.report_sent))
            ReportOutcome.LIMIT_REACHED -> ErrorText(stringResource(Res.string.report_limit_reached))
            ReportOutcome.FAILED -> ErrorText(stringResource(Res.string.report_failed))
            null -> Unit
        }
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
            answers.forEach { answer ->
                PublishedAnswerCard(
                    answer = answer,
                    onReport = if (canReport) ({ reportingAuthorId = answer.authorId }) else null,
                    onShowMyReport = { viewingReportOf = answer },
                )
            }
        }
    }
}

/**
 * Another user's answer. If the user reported it, a flag replaces the menu and shows the report ([onShowMyReport]);
 * otherwise the menu offers reporting ([onReport], `null` while signed out).
 */
@Composable
private fun PublishedAnswerCard(
    answer: PublishedAnswerUiModel,
    onReport: (() -> Unit)?,
    onShowMyReport: () -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = answer.authorName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                )
                when {
                    answer.isReportedByMe -> IconButton(onClick = onShowMyReport) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_flag),
                            contentDescription = stringResource(Res.string.report_marked),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                    onReport != null -> AnswerMenu(onReport = onReport)
                }
            }
            MarkdownText(
                markdown = answer.text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
    }
}

/** "…" menu of another user's answer; for now only "report". */
@Composable
private fun AnswerMenu(onReport: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(Res.drawable.ic_more_horiz),
                contentDescription = stringResource(Res.string.report_answer_menu),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.report_answer)) },
                onClick = {
                    expanded = false
                    onReport()
                },
            )
        }
    }
}
