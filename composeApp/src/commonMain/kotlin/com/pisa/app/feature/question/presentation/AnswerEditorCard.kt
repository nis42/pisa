package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.sharedui.MarkdownFormattingToolbar
import com.pisa.app.core.sharedui.MarkdownTextEditor
import com.pisa.app.core.sharedui.rememberMarkdownSourceMode
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.resources.Res
import com.pisa.app.resources.answer_cancel
import com.pisa.app.resources.answer_label
import com.pisa.app.resources.answer_publish
import com.pisa.app.resources.answer_publish_hint_private
import com.pisa.app.resources.answer_publish_hint_review_again
import com.pisa.app.resources.answer_publish_hint_submit
import com.pisa.app.resources.answer_publish_needs_name
import com.pisa.app.resources.answer_publish_needs_sign_in
import com.pisa.app.resources.answer_save
import com.pisa.app.resources.answer_unsaved
import org.jetbrains.compose.resources.stringResource

/** Editor for the own answer: formatting toolbar, text (WYSIWYG or Markdown), "publish" switch, cancel and save. */
@Composable
internal fun AnswerEditorCard(
    draft: AnswerDraft,
    state: QuestionDetailUiState,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var markdownSource by rememberMarkdownSourceMode()
            MarkdownFormattingToolbar(
                editor = draft.editor,
                markdownSource = markdownSource,
                onMarkdownSourceChange = { markdownSource = it },
                modifier = Modifier.fillMaxWidth(),
            )
            MarkdownTextEditor(
                editor = draft.editor,
                markdownSource = markdownSource,
                label = { Text(stringResource(Res.string.answer_label)) },
                minLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
            PublishSwitch(state = state, publish = draft.publish, onPublishChange = { draft.publish = it })
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (draft.hasUnsavedChanges) stringResource(Res.string.answer_unsaved) else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onCancel, enabled = !state.isSaving) {
                    Text(stringResource(Res.string.answer_cancel))
                }
                Button(onClick = onSave, enabled = draft.canSave(state)) {
                    Text(stringResource(Res.string.answer_save))
                }
            }
        }
    }
}

/**
 * The editor's "publish" switch with a line explaining what saving will do, or what publishing still needs.
 * Turning it off is always possible; turning it on needs a display name.
 */
@Composable
private fun PublishSwitch(state: QuestionDetailUiState, publish: Boolean, onPublishChange: (Boolean) -> Unit) {
    val enabled = !state.isSaving && (state.canPublish || publish)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = publish, enabled = enabled, role = Role.Switch, onValueChange = onPublishChange),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.answer_publish),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            // The row handles clicks, so the switch itself must not (one target for accessibility).
            Switch(checked = publish, onCheckedChange = null, enabled = enabled)
        }
        val displayName = state.displayName
        val explanation = when {
            !state.isSignedIn -> stringResource(Res.string.answer_publish_needs_sign_in)
            displayName == null -> stringResource(Res.string.answer_publish_needs_name)
            !publish -> stringResource(Res.string.answer_publish_hint_private)
            state.hasAnswer && (state.answerStatus == AnswerStatus.PUBLISHED || state.hasOlderPublishedVersion) ->
                stringResource(Res.string.answer_publish_hint_review_again)
            else -> stringResource(Res.string.answer_publish_hint_submit, displayName)
        }
        StatusText(explanation)
    }
}
