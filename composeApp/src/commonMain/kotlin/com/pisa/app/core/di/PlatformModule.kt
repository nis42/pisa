package com.pisa.app.core.di

import org.koin.core.module.Module

/**
 * Supplies platform-specific bindings that cannot live in [appModule] — currently just the
 * Ktor [io.ktor.client.engine.HttpClientEngine].
 *
 * Kept as a single minimal `expect` function per the KMP guidelines: platform differences are
 * isolated to one Koin module per target (androidMain / iosMain / wasmJsMain) rather than
 * spreading `expect/actual` across the codebase.
 */
expect fun platformModule(): Module
