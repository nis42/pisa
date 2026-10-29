package com.pisa.app.core.di

import org.koin.core.annotation.Module

/**
 * Supplies platform-specific bindings that cannot live in common code: the Ktor
 * [io.ktor.client.engine.HttpClientEngine] and the Room `RoomDatabase.Builder<AppDatabase>`.
 *
 * Kept as a single minimal `expect` module per the KMP guidelines: platform differences are
 * isolated to one `actual` module per target (androidMain / iosMain / desktopMain / wasmJsMain)
 * rather than spreading `expect/actual` across the codebase.
 */
@Module
expect class PlatformModule()
