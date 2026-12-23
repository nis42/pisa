package com.pisa.app.core.sharedui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohamedrejeb.richeditor.model.RichTextState
import com.pisa.app.resources.Res
import com.pisa.app.resources.format_bold
import com.pisa.app.resources.format_bullet_list
import com.pisa.app.resources.format_italic
import com.pisa.app.resources.format_markdown_source
import com.pisa.app.resources.format_numbered_list
import com.pisa.app.resources.ic_code
import com.pisa.app.resources.ic_format_bold
import com.pisa.app.resources.ic_format_italic
import com.pisa.app.resources.ic_format_list_bulleted
import com.pisa.app.resources.ic_format_list_numbered
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The formatting that survives as Markdown: bold, italic, bullet and numbered lists. With
 * [onMarkdownSourceChange], a toggle at the end switches the editor to raw Markdown input (see
 * [MarkdownTextEditor]); the formatting buttons are disabled then, the syntax is typed directly.
 */
@Composable
fun MarkdownFormattingToolbar(
    editor: RichTextState,
    modifier: Modifier = Modifier,
    markdownSource: Boolean = false,
    onMarkdownSourceChange: ((Boolean) -> Unit)? = null,
) {
    val formattingEnabled = !markdownSource
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        FormatToggle(
            icon = Res.drawable.ic_format_bold,
            label = Res.string.format_bold,
            checked = formattingEnabled && editor.currentSpanStyle.fontWeight == FontWeight.Bold,
            enabled = formattingEnabled,
            onToggle = { editor.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold)) },
        )
        FormatToggle(
            icon = Res.drawable.ic_format_italic,
            label = Res.string.format_italic,
            checked = formattingEnabled && editor.currentSpanStyle.fontStyle == FontStyle.Italic,
            enabled = formattingEnabled,
            onToggle = { editor.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic)) },
        )
        FormatToggle(
            icon = Res.drawable.ic_format_list_bulleted,
            label = Res.string.format_bullet_list,
            checked = formattingEnabled && editor.isUnorderedList,
            enabled = formattingEnabled,
            onToggle = { editor.toggleUnorderedList() },
        )
        FormatToggle(
            icon = Res.drawable.ic_format_list_numbered,
            label = Res.string.format_numbered_list,
            checked = formattingEnabled && editor.isOrderedList,
            enabled = formattingEnabled,
            onToggle = { editor.toggleOrderedList() },
        )
        if (onMarkdownSourceChange != null) {
            Spacer(modifier = Modifier.weight(1f))
            FormatToggle(
                icon = Res.drawable.ic_code,
                label = Res.string.format_markdown_source,
                checked = markdownSource,
                onToggle = { onMarkdownSourceChange(!markdownSource) },
            )
        }
    }
}

/**
 * Not focusable: taking focus from the editor would collapse its selection, so the formatting could
 * no longer be applied to the selected text.
 */
@Composable
private fun FormatToggle(
    icon: DrawableResource,
    label: StringResource,
    checked: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean = true,
) {
    IconToggleButton(
        checked = checked,
        onCheckedChange = { onToggle() },
        enabled = enabled,
        modifier = Modifier.focusProperties { canFocus = false },
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label))
    }
}
