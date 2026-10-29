package com.pisa.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pisa.app.core.di.appModule
import com.pisa.app.core.di.platformModule
import com.pisa.app.feature.greeting.presentation.GreetingScreen
import com.pisa.app.feature.greeting.presentation.GreetingViewModel
import org.koin.compose.KoinApplication
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.KoinAppDeclaration

/**
 * Single shared entry point rendered by every target (Android [android.app.Activity],
 * iOS `ComposeUIViewController`, Desktop `Window`, Web `CanvasBasedWindow`).
 *
 * Owns Koin initialization so none of the platform entry points need bootstrap code of
 * their own — [platformModule] supplies the per-target Ktor engine and Room database builder.
 *
 * @param platformKoinDeclaration extra platform setup, e.g. `androidContext(...)` on Android.
 */
@Composable
fun App(platformKoinDeclaration: KoinAppDeclaration = {}) {
    KoinApplication(application = {
        platformKoinDeclaration()
        modules(appModule, platformModule())
    }) {
        MaterialTheme {
            Surface(modifier = Modifier) {
                // UDF: state flows down from the ViewModel, actions flow up as events.
                val viewModel = koinViewModel<GreetingViewModel>()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                GreetingScreen(
                    state = uiState,
                    onAction = viewModel::onAction,
                )
            }
        }
    }
}
