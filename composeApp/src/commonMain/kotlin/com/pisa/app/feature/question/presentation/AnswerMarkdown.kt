package com.pisa.app.feature.question.presentation

import androidx.compose.ui.text.TextRange
import com.mohamedrejeb.richeditor.model.RichTextState

/** Characters that would turn into formatting when typed as plain text. Stored with a backslash. */
private const val ESCAPED_CHARS = "\\*_~`<>[]#+$"

/** Start of the Unicode private use area: stands in for [ESCAPED_CHARS] while the editor parses or exports. */
private const val PLACEHOLDER_START = '\uE000'

private val ESCAPE_SEQUENCE = Regex("""\\([\\*_~`<>\[\]#+$])""")

/** Empty lines at the end of an answer; the editor exports them, but they don't survive parsing. */
private val TRAILING_BLANKS = Regex("""(\s|<br>)+$""")

private fun Char.toPlaceholder(): Char = PLACEHOLDER_START + ESCAPED_CHARS.indexOf(this)

private fun Char.isPlaceholder(): Boolean = this - PLACEHOLDER_START in ESCAPED_CHARS.indices

private fun RichTextState.replaceChars(shouldReplace: (Char) -> Boolean, replacement: (Char) -> Char) {
    val text = annotatedString.text
    for (index in text.indices.reversed()) {
        if (shouldReplace(text[index])) {
            replaceTextRange(TextRange(index, index + 1), replacement(text[index]).toString())
        }
    }
}

/**
 * Shows the stored [markdown] in the editor. The editor's parser ignores backslash escapes, so
 * escaped characters pass through it as placeholders and are restored afterwards.
 */
fun RichTextState.setAnswerMarkdown(markdown: String) {
    setMarkdown(ESCAPE_SEQUENCE.replace(markdown) { it.groupValues[1].single().toPlaceholder().toString() })
    val initialSelection = selection
    replaceChars(Char::isPlaceholder) { ESCAPED_CHARS[it - PLACEHOLDER_START] }
    selection = initialSelection
    // The restored characters are part of loading, not edits the user could undo.
    history.clear()
}

/**
 * Exports the text as stored: formatting as Markdown, and characters that were typed as plain text
 * escaped with a backslash, so they don't become formatting when loaded again.
 */
fun RichTextState.toAnswerMarkdown(): String {
    val escapable = copy()
    escapable.replaceChars({ it in ESCAPED_CHARS }, Char::toPlaceholder)
    return escapable.toMarkdown().replace(TRAILING_BLANKS, "").map { char ->
        if (char.isPlaceholder()) "\\${ESCAPED_CHARS[char - PLACEHOLDER_START]}" else char.toString()
    }.joinToString("")
}

/**
 * Answers are stored as Markdown (bold, italic, bullet and numbered lists) and edited WYSIWYG with
 * [RichTextState]. Loading and re-exporting can change insignificant details (e.g. `_x_` → `*x*`, or
 * spaces at the end of a line), so answers are saved and compared in this normalized form.
 */
fun normalizeAnswerMarkdown(markdown: String): String =
    RichTextState().apply { setAnswerMarkdown(markdown) }.toAnswerMarkdown()
