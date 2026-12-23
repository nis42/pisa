package com.pisa.app.core.sharedui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.ui.material3.OutlinedRichTextEditor

/** Whether an editor shows raw Markdown instead of formatted text; saved across configuration changes. */
@Composable
fun rememberMarkdownSourceMode(): MutableState<Boolean> = rememberSaveable { mutableStateOf(false) }

/**
 * Text input for Markdown answers: WYSIWYG ([OutlinedRichTextEditor]) or, with [markdownSource], a plain
 * text field showing the Markdown itself (monospace).
 *
 * [editor] stays the single source of truth in both modes, so callers read and save it as before: every
 * change in the Markdown field is parsed into [editor] right away. Changes made to [editor] from outside
 * (loading a saved answer, discarding a draft) show up in the Markdown field, too.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkdownTextEditor(
    editor: RichTextState,
    markdownSource: Boolean,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    minLines: Int = 1,
) {
    if (!markdownSource) {
        OutlinedRichTextEditor(
            state = editor,
            label = label,
            placeholder = placeholder,
            minLines = minLines,
            modifier = modifier,
        )
        return
    }
    // What the user typed, kept as is (the editor's export normalizes, e.g. drops trailing empty lines).
    var source by remember(editor) { mutableStateOf(editor.toMarkdownText()) }
    // The editor's export as of the last change from this field; anything else came from outside.
    var synced by remember(editor) { mutableStateOf(source) }
    val exported = remember(editor.annotatedString) { editor.toMarkdownText() }
    LaunchedEffect(exported) {
        if (exported != synced) {
            source = exported
            synced = exported
        }
    }
    OutlinedTextField(
        value = source,
        onValueChange = { text ->
            source = text
            editor.setMarkdownText(text)
            synced = editor.toMarkdownText()
        },
        label = label,
        placeholder = placeholder,
        minLines = minLines,
        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
        modifier = modifier,
    )
}
