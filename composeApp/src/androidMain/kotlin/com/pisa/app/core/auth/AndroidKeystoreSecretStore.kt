package com.pisa.app.core.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Encrypts each secret with an AES-256-GCM key that lives in the Android Keystore (hardware-backed
 * where available, never extractable) and keeps the ciphertext in private SharedPreferences.
 *
 * If the key is gone or unusable, e.g. because the preferences were restored from a backup onto another
 * device, the ciphertext can't be decrypted: the entry is dropped and reads return `null`.
 */
@OptIn(ExperimentalEncodingApi::class)
class AndroidKeystoreSecretStore(context: Context) : SecretStore {

    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override suspend fun get(key: String): String? = withContext(Dispatchers.IO) {
        val stored = preferences.getString(key, null) ?: return@withContext null
        try {
            decrypt(Base64.decode(stored))
        } catch (_: GeneralSecurityException) {
            preferences.edit().remove(key).apply()
            null
        } catch (_: IllegalArgumentException) {
            preferences.edit().remove(key).apply()
            null
        }
    }

    override suspend fun put(key: String, value: String) {
        withContext(Dispatchers.IO) {
            // commit(): the caller expects the secret to be persisted when this returns.
            preferences.edit().putString(key, Base64.encode(encrypt(value))).commit()
        }
    }

    override suspend fun remove(key: String) {
        withContext(Dispatchers.IO) { preferences.edit().remove(key).commit() }
    }

    /** Returns IV followed by the ciphertext (with the GCM tag). */
    private fun encrypt(plain: String): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        return cipher.iv + cipher.doFinal(plain.encodeToByteArray())
    }

    private fun decrypt(data: ByteArray): String {
        val iv = data.copyOfRange(0, IV_LENGTH_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        }
        return cipher.doFinal(data, IV_LENGTH_BYTES, data.size - IV_LENGTH_BYTES).decodeToString()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFERENCES_NAME = "pisa_secrets"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "pisa_secret_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE_BITS = 256
        const val IV_LENGTH_BYTES = 12
        const val TAG_LENGTH_BITS = 128
    }
}
