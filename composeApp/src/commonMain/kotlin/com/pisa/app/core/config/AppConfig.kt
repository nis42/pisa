package com.pisa.app.core.config

/**
 * Build-time app configuration, injected via Koin so consumers never read [com.pisa.app.BuildKonfig]
 * directly and tests can pass their own values.
 *
 * @property apiBaseUrl Base URL all API requests are resolved against; must end with `/`.
 */
data class AppConfig(
    val apiBaseUrl: String,
)
