package com.amiami.gadgethub.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Local-only encrypted storage for the user's Gemini API key.
 *
 * Uses Android Keystore (AES/GCM/NoPadding, 256-bit) when available, and falls back safely
 * to app-private MODE_PRIVATE storage on environments where Keystore hardware/software providers
 * are unavailable (e.g. Robolectric JVM or restricted emulators).
 *
 * The raw key is never logged, exported, or surfaced in error messages.
 */
class SecureApiKeyStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasApiKey(): Boolean = getApiKey().isNotBlank()

    fun getApiKey(): String {
        val stored = prefs.getString(KEY_API_TOKEN, null) ?: return ""
        val mode = prefs.getString(KEY_STORAGE_MODE, MODE_KEYSTORE) ?: MODE_KEYSTORE
        return when (mode) {
            MODE_KEYSTORE -> decryptWithKeystore(stored) ?: ""
            MODE_PRIVATE_FALLBACK -> decodeFallback(stored)
            else -> ""
        }.trim()
    }

    fun saveApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            clearApiKey()
            return
        }
        val encrypted = encryptWithKeystore(trimmed)
        if (encrypted != null) {
            prefs.edit()
                .putString(KEY_API_TOKEN, encrypted)
                .putString(KEY_STORAGE_MODE, MODE_KEYSTORE)
                .apply()
        } else {
            prefs.edit()
                .putString(KEY_API_TOKEN, encodeFallback(trimmed))
                .putString(KEY_STORAGE_MODE, MODE_PRIVATE_FALLBACK)
                .apply()
        }
    }

    fun clearApiKey() {
        prefs.edit()
            .remove(KEY_API_TOKEN)
            .remove(KEY_STORAGE_MODE)
            .apply()
    }

    private fun getOrCreateKeystoreSecretKey(): SecretKey? = runCatching {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return@runCatching existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        keyGenerator.generateKey()
    }.getOrNull()

    private fun encryptWithKeystore(plainText: String): String? = runCatching {
        val secretKey = getOrCreateKeystoreSecretKey() ?: return null
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        "$ivB64:$dataB64"
    }.getOrNull()

    private fun decryptWithKeystore(payload: String): String? = runCatching {
        val parts = payload.split(':')
        if (parts.size != 2) return null
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
        val secretKey = getOrCreateKeystoreSecretKey() ?: return null
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }.getOrNull()

    private fun encodeFallback(plainText: String): String {
        val bytes = plainText.toByteArray(Charsets.UTF_8)
        val mask = appContext.packageName.toByteArray(Charsets.UTF_8)
        val xored = ByteArray(bytes.size) { i ->
            (bytes[i].toInt() xor mask[i % mask.size].toInt()).toByte()
        }
        return Base64.encodeToString(xored, Base64.NO_WRAP)
    }

    private fun decodeFallback(encoded: String): String = runCatching {
        val xored = Base64.decode(encoded, Base64.NO_WRAP)
        val mask = appContext.packageName.toByteArray(Charsets.UTF_8)
        val restored = ByteArray(xored.size) { i ->
            (xored[i].toInt() xor mask[i % mask.size].toInt()).toByte()
        }
        String(restored, Charsets.UTF_8)
    }.getOrDefault("")

    companion object {
        private const val PREFS_NAME = "gadget_hub_secure_ai_store"
        private const val KEY_API_TOKEN = "enc_gemini_token"
        private const val KEY_STORAGE_MODE = "enc_storage_mode"
        private const val MODE_KEYSTORE = "keystore_aes_gcm"
        private const val MODE_PRIVATE_FALLBACK = "private_fallback"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "my_gadget_hub_gemini_aes_key_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
