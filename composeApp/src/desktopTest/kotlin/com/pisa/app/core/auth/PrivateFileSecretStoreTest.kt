package com.pisa.app.core.auth

import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class PrivateFileSecretStoreTest {

    private val directory: File = Files.createTempDirectory("pisa-secrets-test").toFile()
    private val store = PrivateFileSecretStore(directory)

    @AfterTest
    fun cleanUp() {
        directory.deleteRecursively()
    }

    @Test
    fun `returns null for an unknown key`() = runTest {
        assertNull(store.get("session"))
    }

    @Test
    fun `stores and reads back a value with special characters`() = runTest {
        val value = """{"token":"a\"b","emoji":"🍄","umlaut":"äöü"}"""

        store.put("session", value)

        assertEquals(value, store.get("session"))
    }

    @Test
    fun `put overwrites an existing value`() = runTest {
        store.put("session", "first")
        store.put("session", "second")

        assertEquals("second", store.get("session"))
    }

    @Test
    fun `remove deletes the value and tolerates a missing one`() = runTest {
        store.put("session", "value")

        store.remove("session")
        store.remove("session")

        assertNull(store.get("session"))
    }

    @Test
    fun `the file is only accessible to its owner`() = runTest {
        store.put("session", "value")

        val permissions = Files.getPosixFilePermissions(File(directory, "session").toPath())

        assertEquals(setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE), permissions)
    }

    @Test
    fun `the value is not stored as plain text`() = runTest {
        store.put("session", "secret-token")

        assertFalse(File(directory, "session").readText().contains("secret-token"))
    }

    @Test
    fun `a key cannot escape the directory`() = runTest {
        store.put("../evil", "value")

        assertEquals(listOf("evil"), directory.listFiles().orEmpty().map { it.name })
    }
}
