package com.pisa.app.core.auth

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SecureSessionStoreTest {

    private class FakeSecretStore(initial: Map<String, String> = emptyMap()) : SecretStore {
        val entries = initial.toMutableMap()
        var reads = 0

        override suspend fun get(key: String): String? {
            reads++
            return entries[key]
        }

        override suspend fun put(key: String, value: String) {
            entries[key] = value
        }

        override suspend fun remove(key: String) {
            entries.remove(key)
        }
    }

    private val session = AuthSession(accessToken = "access", refreshToken = "refresh", userId = "user-1", email = "a@b.de")

    @Test
    fun `no session when nothing is stored`() = runTest {
        assertNull(SecureSessionStore(FakeSecretStore()).get())
    }

    @Test
    fun `a saved session survives a restart`() = runTest {
        // Given
        val secrets = FakeSecretStore()
        SecureSessionStore(secrets).save(session)

        // When: a new store instance, like after restarting the app
        val restored = SecureSessionStore(secrets).get()

        // Then
        assertEquals(session, restored)
    }

    @Test
    fun `the session is stored under a single key`() = runTest {
        val secrets = FakeSecretStore()

        SecureSessionStore(secrets).save(session)

        assertEquals(setOf("session"), secrets.entries.keys)
    }

    @Test
    fun `clear removes the session from the secret store`() = runTest {
        val secrets = FakeSecretStore()
        val store = SecureSessionStore(secrets)
        store.save(session)

        store.clear()

        assertNull(store.get())
        assertEquals(emptyMap(), secrets.entries)
    }

    @Test
    fun `the secret store is only read once`() = runTest {
        // Given: a session saved by an earlier run
        val secrets = FakeSecretStore(mapOf("session" to Json.encodeToString(session)))
        val store = SecureSessionStore(secrets)

        // When
        repeat(3) { store.get() }

        // Then
        assertEquals(1, secrets.reads)
    }

    @Test
    fun `an unreadable entry is dropped and means signed out`() = runTest {
        // Given
        val secrets = FakeSecretStore(mapOf("session" to "not json"))

        // When
        val result = SecureSessionStore(secrets).get()

        // Then
        assertNull(result)
        assertEquals(emptyMap(), secrets.entries)
    }

    @Test
    fun `observe emits the stored session first and then changes`() = runTest {
        // Given
        val secrets = FakeSecretStore()
        val store = SecureSessionStore(secrets)
        store.save(session)

        store.observe().test {
            assertEquals(session, awaitItem())

            // When
            store.clear()

            // Then
            assertNull(awaitItem())
        }
    }
}
