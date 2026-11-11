package com.pisa.app

import androidx.compose.runtime.Composable
import com.pisa.app.core.designsystem.component.GlassBackground
import com.pisa.app.core.designsystem.theme.PisaTheme
import com.pisa.app.core.di.PisaKoinApplication
import com.pisa.app.navigation.AppNavigation
import org.koin.compose.KoinApplication
import org.koin.dsl.KoinAppDeclaration
import org.koin.plugin.module.dsl.koinConfiguration

/**
 * Single shared entry point rendered by every target (Android [android.app.Activity],
 * iOS `ComposeUIViewController`, Desktop `Window`, Web `CanvasBasedWindow`).
 *
 * Owns Koin initialization so none of the platform entry points need bootstrap code of
 * their own — `PlatformModule` supplies the per-target Ktor engine and Room database builder.
 *
 * @param platformKoinDeclaration extra platform setup, e.g. `androidContext(...)` on Android.
 */
@Composable
fun App(platformKoinDeclaration: KoinAppDeclaration = {}) {
    KoinApplication(configuration = koinConfiguration<PisaKoinApplication>(platformKoinDeclaration)) {
        PisaTheme {
            GlassBackground {
                AppNavigation()
            }
        }
    }
}
