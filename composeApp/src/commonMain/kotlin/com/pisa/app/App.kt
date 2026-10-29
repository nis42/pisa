package com.pisa.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pisa.app.core.di.appModule
import com.pisa.app.core.di.platformModule
import com.pisa.app.feature.question.presentation.QuestionListRoute
import org.koin.compose.KoinApplication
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
                QuestionListRoute()
            }
        }
    }
}
