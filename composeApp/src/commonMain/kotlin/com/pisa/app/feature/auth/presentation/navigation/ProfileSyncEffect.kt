package com.pisa.app.feature.auth.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.pisa.app.feature.auth.domain.usecase.SyncProfileWhenSignedInUseCase
import kotlinx.coroutines.flow.collect
import org.koin.compose.koinInject

/**
 * Syncs the user's profile whenever someone signs in, and at app start if a session already exists, so
 * the display name and publishing default are there on a new device. Has no UI; the app shell places it
 * once, high in the tree. Failures are not shown: a pending change is marked where the profile is edited.
 */
@Composable
fun ProfileSyncEffect() {
    val syncWhenSignedIn = koinInject<SyncProfileWhenSignedInUseCase>()
    LaunchedEffect(syncWhenSignedIn) {
        syncWhenSignedIn().collect()
    }
}
