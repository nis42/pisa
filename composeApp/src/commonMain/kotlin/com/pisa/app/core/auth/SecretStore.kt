package com.pisa.app.core.auth

/**
 * Stores small secrets (such as the session tokens) in the platform's protected storage: Android
 * Keystore, iOS / macOS Keychain. Implementations are bound per target in `PlatformModule`.
 *
 * Reads never throw for "not there" or "can't be decrypted any more" (e.g. after restoring a backup on
 * another device): they return `null`, which callers treat as signed out.
 */
interface SecretStore {
    suspend fun get(key: String): String?

    suspend fun put(key: String, value: String)

    suspend fun remove(key: String)
}
