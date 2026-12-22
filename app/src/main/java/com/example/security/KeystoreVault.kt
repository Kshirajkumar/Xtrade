package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Hardware-backed Android Keystore AES-256-GCM vault for user-supplied
 * Gemini/OpenRouter API keys and salted PBKDF2 App PIN verification.
 * Zero plaintext secrets ever touch SharedPreferences or logs.
 */
class KeystoreVault(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "glass_ledger_vault"
        private const val KEY_ALIAS = "glass_ledger_master_aes"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        private const val KEY_PIN_HASH = "pin_pbkdf2_hash"
        private const val KEY_PIN_SALT = "pin_pbkdf2_salt"
        private const val KEY_GEMINI_API = "byo_gemini_api_key"
        private const val KEY_OPENROUTER_API = "byo_openrouter_api_key"
        private const val KEY_LOCAL_LAN_TOKEN = "byo_local_lan_token"

        private const val PBKDF2_ITERATIONS = 12_000
        private const val PBKDF2_KEY_BITS = 256
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + ciphertext.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? {
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 2) return null
            val ivLen = combined[0].toInt() and 0xFF
            if (combined.size <= 1 + ivLen) return null
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    // --- PIN Management (Salted PBKDF2-HMAC-SHA256) ---

    fun hasPin(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty()

    fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derivePinHash(pin, salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        prefs.edit()
            .putString(KEY_PIN_SALT, encrypt(saltB64))
            .putString(KEY_PIN_HASH, encrypt(hashB64))
            .commit()
    }

    fun verifyPin(pin: String): Boolean {
        val encSalt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val encHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val saltB64 = decrypt(encSalt) ?: return false
        val expectedHashB64 = decrypt(encHash) ?: return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(expectedHashB64, Base64.NO_WRAP)
        val candidateHash = derivePinHash(pin, salt)
        return MessageDigest.isEqual(expectedHash, candidateHash)
    }

    fun clearPin() {
        prefs.edit().remove(KEY_PIN_SALT).remove(KEY_PIN_HASH).commit()
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    // --- BYO API Keys (Encrypted on-device) ---

    fun setGeminiApiKey(key: String) = storeSecret(KEY_GEMINI_API, key.trim())
    fun getGeminiApiKey(): String = readSecret(KEY_GEMINI_API)
    fun hasGeminiApiKey(): Boolean = getGeminiApiKey().isNotBlank()

    fun setOpenRouterApiKey(key: String) = storeSecret(KEY_OPENROUTER_API, key.trim())
    fun getOpenRouterApiKey(): String = readSecret(KEY_OPENROUTER_API)
    fun hasOpenRouterApiKey(): Boolean = getOpenRouterApiKey().isNotBlank()

    fun setLocalLanToken(token: String) = storeSecret(KEY_LOCAL_LAN_TOKEN, token.trim())
    fun getLocalLanToken(): String = readSecret(KEY_LOCAL_LAN_TOKEN)

    fun maskKey(key: String): String {
        if (key.isBlank()) return "Not configured"
        if (key.length <= 10) return "••••••"
        return "${key.take(6)}••••${key.takeLast(4)}"
    }

    private fun storeSecret(prefKey: String, value: String) {
        if (value.isBlank()) {
            prefs.edit().remove(prefKey).commit()
        } else {
            prefs.edit().putString(prefKey, encrypt(value)).commit()
        }
    }

    private fun readSecret(prefKey: String): String {
        val enc = prefs.getString(prefKey, null) ?: return ""
        return decrypt(enc).orEmpty()
    }
}
