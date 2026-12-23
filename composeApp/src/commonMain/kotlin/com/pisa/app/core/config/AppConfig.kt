package com.pisa.app.core.config

/**
 * Build-time app configuration, injected via Koin so consumers never read [com.pisa.app.BuildKonfig]
 * directly and tests can pass their own values.
 *
 * @property apiBaseUrl Base URL all API requests are resolved against (the Supabase project URL);
 *   must end with `/`. Paths are relative to it, e.g. `rest/v1/questions` or `auth/v1/token`.
 * @property apiKey Public (publishable) Supabase key sent as the `apikey` header with every request.
 *   Not a secret: what a client may do is decided by the row level security policies.
 */
data class AppConfig(
    val apiBaseUrl: String,
    val apiKey: String,
)
