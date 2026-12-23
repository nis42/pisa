package com.pisa.app.core.auth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/**
 * Keeps the [AuthSession] in the platform's [SecretStore] (one JSON entry) and mirrors it in memory,
 * so reads by the HTTP client on every request don't touch the secure storage.
 */
@Single
class SecureSessionStore(
    private val secrets: SecretStore,
) : SessionStore {

    private val mutex = Mutex()
    private val current = MutableStateFlow<AuthSession?>(null)
    private var loaded = false

    override fun observe(): Flow<AuthSession?> = flow {
        loadOnce()
        emitAll(current)
    }

    override suspend fun get(): AuthSession? {
        loadOnce()
        return current.value
    }

    override suspend fun save(session: AuthSession) {
        mutex.withLock {
            secrets.put(KEY, Json.encodeToString(session))
            loaded = true
            current.value = session
        }
    }

    override suspend fun clear() {
        mutex.withLock {
            secrets.remove(KEY)
            loaded = true
            current.value = null
        }
    }

    private suspend fun loadOnce() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            current.value = secrets.get(KEY)?.let { decode(it) }
            loaded = true
        }
    }

    /** An entry that can't be read is dropped: the user simply has to sign in again. */
    private suspend fun decode(json: String): AuthSession? = try {
        Json.decodeFromString<AuthSession>(json)
    } catch (_: SerializationException) {
        secrets.remove(KEY)
        null
    } catch (_: IllegalArgumentException) {
        secrets.remove(KEY)
        null
    }

    private companion object {
        const val KEY = "session"
    }
}
