package com.pisa.app.core.sharedui

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.pisa.app.resources.Res
import com.pisa.app.resources.unsaved_changes_cancel
import com.pisa.app.resources.unsaved_changes_discard
import com.pisa.app.resources.unsaved_changes_save
import com.pisa.app.resources.unsaved_changes_text
import com.pisa.app.resources.unsaved_changes_title
import org.jetbrains.compose.resources.stringResource

/**
 * Asks what happens to unsaved changes before the user leaves: save them, discard them, or stay.
 *
 * @param canDiscard false while a save is still running: it can't be taken back, so there is nothing to discard yet.
 */
@Composable
fun UnsavedChangesDialog(canDiscard: Boolean, onSave: () -> Unit, onDiscard: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.unsaved_changes_title)) },
        text = { Text(stringResource(Res.string.unsaved_changes_text)) },
        confirmButton = {
            TextButton(onClick = onSave) { Text(stringResource(Res.string.unsaved_changes_save)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onCancel) { Text(stringResource(Res.string.unsaved_changes_cancel)) }
                TextButton(onClick = onDiscard, enabled = canDiscard) {
                    Text(stringResource(Res.string.unsaved_changes_discard))
                }
            }
        },
    )
}
