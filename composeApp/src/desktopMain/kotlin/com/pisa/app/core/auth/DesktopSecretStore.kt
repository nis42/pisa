package com.pisa.app.core.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.TimeUnit
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** The best [SecretStore] available on this desktop OS: the Keychain on macOS, otherwise a private file. */
fun createDesktopSecretStore(): SecretStore {
    val isMac = System.getProperty("os.name").orEmpty().startsWith("Mac", ignoreCase = true)
    return if (isMac) MacKeychainSecretStore() else PrivateFileSecretStore(File(System.getProperty("user.home"), ".pisa/secrets"))
}

/**
 * Stores secrets as generic passwords in the macOS login Keychain, through the system's own
 * `/usr/bin/security` tool, so no native library is needed. Commands are sent over stdin, not as
 * arguments, so a secret never shows up in the process list. Items created this way can be read by
 * that tool without a permission prompt.
 *
 * Values are Base64-encoded, which keeps them free of characters that need quoting and makes sure
 * `security` returns them as plain text.
 */
@OptIn(ExperimentalEncodingApi::class)
class MacKeychainSecretStore(
    private val service: String = SERVICE,
) : SecretStore {

    override suspend fun get(key: String): String? = withContext(Dispatchers.IO) {
        val result = run(listOf(SECURITY, "find-generic-password", "-s", service, "-a", key, "-w"))
        if (result.exitCode != 0) return@withContext null
        try {
            Base64.decode(result.output.trim()).decodeToString()
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    override suspend fun put(key: String, value: String) {
        withContext(Dispatchers.IO) {
            val encoded = Base64.encode(value.encodeToByteArray())
            // -U updates the item if it exists. Base64 has no quotes, so single quoting is safe.
            val command = "add-generic-password -U -s '$service' -a '$key' -w '$encoded'\n"
            val result = run(listOf(SECURITY, "-i"), stdin = command)
            check(result.exitCode == 0) { "Could not write to the Keychain (exit ${result.exitCode})" }
        }
    }

    override suspend fun remove(key: String) {
        withContext(Dispatchers.IO) {
            // Exit code 44 = not found, which is fine here.
            run(listOf(SECURITY, "delete-generic-password", "-s", service, "-a", key))
        }
    }

    private class CommandResult(val exitCode: Int, val output: String)

    private fun run(command: List<String>, stdin: String? = null): CommandResult {
        val process = ProcessBuilder(command).redirectErrorStream(false).start()
        if (stdin != null) process.outputStream.use { it.write(stdin.encodeToByteArray()) } else process.outputStream.close()
        // The tool's output is small, so reading it after the process ended can't block it.
        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            error("The security tool did not respond")
        }
        return CommandResult(process.exitValue(), process.inputStream.readBytes().decodeToString())
    }

    private companion object {
        const val SECURITY = "/usr/bin/security"
        const val SERVICE = "com.pisa.app"
        const val TIMEOUT_SECONDS = 15L
    }
}

/**
 * Fallback for Windows and Linux, where no system keystore is wired up yet: a file in the user's home
 * directory that only the owner can read (on POSIX systems). Weaker than a keystore, the tokens are not
 * encrypted: anyone who can read the user's files can read them.
 */
@OptIn(ExperimentalEncodingApi::class)
class PrivateFileSecretStore(private val directory: File) : SecretStore {

    override suspend fun get(key: String): String? = withContext(Dispatchers.IO) {
        val file = file(key)
        if (!file.exists()) return@withContext null
        try {
            Base64.decode(file.readText()).decodeToString()
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    override suspend fun put(key: String, value: String) {
        withContext(Dispatchers.IO) {
            directory.mkdirs()
            val file = file(key)
            // Create the file owner-only first, then write, so the content is never briefly world-readable.
            if (!file.exists()) {
                try {
                    Files.createFile(file.toPath(), PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
                } catch (_: UnsupportedOperationException) {
                    file.createNewFile()
                }
            }
            file.writeText(Base64.encode(value.encodeToByteArray()))
        }
    }

    override suspend fun remove(key: String) {
        withContext(Dispatchers.IO) { file(key).delete() }
    }

    private fun file(key: String): File = File(directory, key.filter { it.isLetterOrDigit() || it == '_' || it == '-' })
}
