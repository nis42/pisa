package com.pisa.app.core.auth

import kotlinx.browser.localStorage

/**
 * Keeps secrets in the browser's `localStorage`. Unlike the native stores this is *not* protected: any
 * script running on the page can read it, so the page must not load untrusted scripts. It is the usual
 * place for a web app's session tokens (supabase-js does the same); there is no better browser API.
 */
class LocalStorageSecretStore(
    private val prefix: String = "pisa.secret.",
) : SecretStore {
    override suspend fun get(key: String): String? = localStorage.getItem(prefix + key)

    override suspend fun put(key: String, value: String) {
        localStorage.setItem(prefix + key, value)
    }

    override suspend fun remove(key: String) {
        localStorage.removeItem(prefix + key)
    }
}
