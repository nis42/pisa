package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pisa.app.feature.question.domain.entity.REPORT_COMMENT_MAX_LENGTH
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.resources.Res
import com.pisa.app.resources.answer_cancel
import com.pisa.app.resources.report_comment
import com.pisa.app.resources.report_dialog_text
import com.pisa.app.resources.report_dialog_title
import com.pisa.app.resources.report_info_close
import com.pisa.app.resources.report_info_comment
import com.pisa.app.resources.report_info_reason
import com.pisa.app.resources.report_info_text
import com.pisa.app.resources.report_info_title
import com.pisa.app.resources.report_reason_inappropriate
import com.pisa.app.resources.report_reason_other
import com.pisa.app.resources.report_reason_spam
import com.pisa.app.resources.report_reason_wrong_or_dangerous
import com.pisa.app.resources.report_send
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Asks why an answer is reported (a reason is required, a comment optional) and sends the report. */
@Composable
internal fun ReportAnswerDialog(
    isSending: Boolean,
    onReport: (reason: ReportReason, comment: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf<ReportReason?>(null) }
    var comment by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        title = { Text(stringResource(Res.string.report_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(Res.string.report_dialog_text), style = MaterialTheme.typography.bodyMedium)
                Column(modifier = Modifier.selectableGroup()) {
                    ReportReason.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = reason == option,
                                    enabled = !isSending,
                                    role = Role.RadioButton,
                                    onClick = { reason = option },
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // The row handles clicks (one target for accessibility).
                            RadioButton(selected = reason == option, onClick = null, enabled = !isSending)
                            Text(
                                text = stringResource(option.label()),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(REPORT_COMMENT_MAX_LENGTH) },
                    label = { Text(stringResource(Res.string.report_comment)) },
                    enabled = !isSending,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            val selected = reason
            TextButton(
                onClick = { if (selected != null) onReport(selected, comment) },
                enabled = selected != null && !isSending,
            ) {
                Text(stringResource(Res.string.report_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSending) {
                Text(stringResource(Res.string.answer_cancel))
            }
        },
    )
}

/** Shows the user's own report of an answer (read-only); moderators are still to decide. */
@Composable
internal fun MyReportDialog(reason: ReportReason, comment: String?, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.report_info_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.report_info_reason, stringResource(reason.label())),
                    style = MaterialTheme.typography.bodyLarge,
                )
                comment?.let {
                    Text(
                        text = stringResource(Res.string.report_info_comment, it),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    text = stringResource(Res.string.report_info_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.report_info_close)) } },
    )
}

private fun ReportReason.label(): StringResource = when (this) {
    ReportReason.INAPPROPRIATE -> Res.string.report_reason_inappropriate
    ReportReason.WRONG_OR_DANGEROUS -> Res.string.report_reason_wrong_or_dangerous
    ReportReason.SPAM -> Res.string.report_reason_spam
    ReportReason.OTHER -> Res.string.report_reason_other
}
