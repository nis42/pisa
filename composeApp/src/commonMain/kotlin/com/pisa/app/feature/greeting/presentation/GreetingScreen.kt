package com.pisa.app.feature.greeting.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Leaf/reusable composable: only immutable state + action lambda, no ViewModel reference
 * (see Universal Hard Constraint #1).
 */
@Composable
fun GreetingScreen(
    state: GreetingUiState,
    onAction: (GreetingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        when {
            // Nothing cached yet: initial load or initial failure.
            state.message == null && state.syncError == null -> CircularProgressIndicator()
            state.message == null -> SyncError(reason = state.syncError.orEmpty(), onAction = onAction)
            else -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(text = state.message, style = MaterialTheme.typography.headlineSmall)
                if (state.isPendingSync) {
                    Text(text = "Lokal gespeichert – wird synchronisiert", style = MaterialTheme.typography.bodySmall)
                }
                if (state.syncError != null) SyncError(reason = state.syncError, onAction = onAction)
                GreetingEditor(enabled = !state.isSyncing, onAction = onAction)
            }
        }
    }
}

@Composable
private fun SyncError(reason: String, onAction: (GreetingAction) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Fehler: $reason")
        Button(onClick = { onAction(GreetingAction.Retry) }) {
            Text("Erneut versuchen")
        }
    }
}

@Composable
private fun GreetingEditor(enabled: Boolean, onAction: (GreetingAction) -> Unit) {
    var draft by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = draft, onValueChange = { draft = it }, label = { Text("Neuer Gruß") })
        Button(
            onClick = {
                onAction(GreetingAction.UpdateGreeting(draft))
                draft = ""
            },
            enabled = enabled && draft.isNotBlank(),
        ) {
            Text("Speichern")
        }
    }
}
