package com.pisa.app.feature.moderation.presentation.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.feature.moderation.presentation.ModerationEntryViewModel
import com.pisa.app.feature.moderation.presentation.ModerationRoot
import com.pisa.app.resources.Res
import com.pisa.app.resources.moderation_entry_open
import com.pisa.app.resources.moderation_entry_text
import com.pisa.app.resources.moderation_title
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Serializable
data object ModerationRoute

fun NavController.navigateToModeration() = navigate(ModerationRoute)

/** Adds the moderation screen; the app shell places it in the "More" tab. */
fun NavGraphBuilder.moderationScreen(onNavigateUp: () -> Unit) {
    composable<ModerationRoute> {
        ModerationRoot(onNavigateUp = onNavigateUp)
    }
}

/**
 * Card that opens the moderation screen, shown only to moderators and admins (nothing for everybody else).
 * The app shell places it in the "More" tab.
 */
@Composable
fun ModerationEntry(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ModerationEntryViewModel = koinViewModel(),
) {
    val canModerate by viewModel.canModerate.collectAsStateWithLifecycle()
    if (!canModerate) return
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.moderation_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(Res.string.moderation_entry_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.moderation_entry_open))
            }
        }
    }
}
