package com.pisa.app.core.sharedui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import com.pisa.app.resources.format_numbered_list
import com.pisa.app.resources.ic_format_bold
import com.pisa.app.resources.ic_format_italic
import com.pisa.app.resources.ic_format_list_bulleted
import com.pisa.app.resources.ic_format_list_numbered
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The formatting that survives as Markdown: bold, italic, bullet and numbered lists. */
@Composable
fun MarkdownFormattingToolbar(editor: RichTextState, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        FormatToggle(
            icon = Res.drawable.ic_format_bold,
            label = Res.string.format_bold,
            checked = editor.currentSpanStyle.fontWeight == FontWeight.Bold,
            onToggle = { editor.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold)) },
        )
        FormatToggle(
            icon = Res.drawable.ic_format_italic,
            label = Res.string.format_italic,
            checked = editor.currentSpanStyle.fontStyle == FontStyle.Italic,
            onToggle = { editor.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic)) },
        )
        FormatToggle(
            icon = Res.drawable.ic_format_list_bulleted,
            label = Res.string.format_bullet_list,
            checked = editor.isUnorderedList,
            onToggle = { editor.toggleUnorderedList() },
        )
        FormatToggle(
            icon = Res.drawable.ic_format_list_numbered,
            label = Res.string.format_numbered_list,
            checked = editor.isOrderedList,
            onToggle = { editor.toggleOrderedList() },
        )
    }
}

/**
 * Not focusable: taking focus from the editor would collapse its selection, so the formatting could
 * no longer be applied to the selected text.
 */
@Composable
private fun FormatToggle(icon: DrawableResource, label: StringResource, checked: Boolean, onToggle: () -> Unit) {
    IconToggleButton(
        checked = checked,
        onCheckedChange = { onToggle() },
        modifier = Modifier.focusProperties { canFocus = false },
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label))
    }
}
