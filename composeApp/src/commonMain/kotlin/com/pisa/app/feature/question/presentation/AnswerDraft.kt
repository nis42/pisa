package com.pisa.app.feature.question.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.pisa.app.core.sharedui.normalizeMarkdownText
import com.pisa.app.core.sharedui.setMarkdownText
import com.pisa.app.core.sharedui.toMarkdownText

/**
 * The own answer while it is being edited: the text in [editor] and the "publish" choice in [publish]. Both
 * survive configuration changes and are handed to the ViewModel only on save.
 *
 * [markdown] is the editor's text as it would be stored; [hasUnsavedChanges] whether text or choice differ
 * from the saved answer.
 */
@Stable
internal class AnswerDraft(
    val editor: RichTextState,
    publishState: MutableState<Boolean>,
    val markdown: String,
    val hasUnsavedChanges: Boolean,
) {
    var publish: Boolean by publishState

    /** Something worth saving: a change, but not an empty new answer (even if only the switch changed). */
    fun canSave(state: QuestionDetailUiState): Boolean =
        hasUnsavedChanges && (state.hasAnswer || markdown.isNotBlank()) && !state.isSaving
}

/**
 * The [AnswerDraft] for [state]. It is filled from the saved answer once per editing session, when
 * [QuestionDetailUiState.isEditing] turns on; later answer emissions (e.g. a sync) don't replace it.
 */
@Composable
internal fun rememberAnswerDraft(state: QuestionDetailUiState): AnswerDraft {
    val editor = rememberRichTextState()
    val publish = rememberSaveable { mutableStateOf(false) }
    var isFilled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.isEditing, state.isLoading) {
        when {
            !state.isEditing -> isFilled = false
            !state.isLoading && !isFilled -> {
                editor.setMarkdownText(state.answer)
                publish.value = state.initialPublish
                isFilled = true
            }
        }
    }
    // annotatedString changes with every text or formatting edit, so this re-exports only then.
    val markdown = remember(editor.annotatedString) { normalizeMarkdownText(editor.toMarkdownText()) }
    val hasUnsavedChanges = isFilled && state.hasUnsavedChanges(markdown, publish.value)
    return AnswerDraft(editor, publish, markdown, hasUnsavedChanges)
}
