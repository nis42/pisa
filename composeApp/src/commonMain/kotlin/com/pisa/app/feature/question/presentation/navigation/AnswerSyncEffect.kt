package com.pisa.app.feature.question.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.pisa.app.feature.question.domain.usecase.SyncAnswersWhenSignedInUseCase
import kotlinx.coroutines.flow.collect
import org.koin.compose.koinInject

/**
 * Syncs the user's answers whenever someone signs in, and at app start if a session already exists.
 * Has no UI; the app shell places it once, high in the tree, so it runs as long as the app does.
 * Failures are not shown: an answer that did not sync stays marked as pending where it is displayed.
 */
@Composable
fun AnswerSyncEffect() {
    val syncWhenSignedIn = koinInject<SyncAnswersWhenSignedInUseCase>()
    LaunchedEffect(syncWhenSignedIn) {
        syncWhenSignedIn().collect()
    }
}
