package com.pisa.app.core.sharedui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.ui.material3.RichText

/** Shows text stored as Markdown (see [setMarkdownText]) read-only, with its formatting. */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val state = remember(markdown) { RichTextState().apply { setMarkdownText(markdown) } }
    RichText(state = state, modifier = modifier, style = style)
}
