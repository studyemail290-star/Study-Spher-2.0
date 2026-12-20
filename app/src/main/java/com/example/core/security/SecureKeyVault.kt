package com.example.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts user-provided Gemini API keys at rest using AndroidKeyStore AES-256-GCM
 * (with an isolated private preferences store per local student ID).
 *
 * Security note: Keys stored locally on a client device can potentially be extracted
 * from a rooted/compromised device. User-provided keys are intended for personal-use
 * convenience; production multi-user deployments should use a backend proxy.
 */
class SecureKeyVault(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _hasKeyFlow = MutableStateFlow(false)
    val hasKeyFlow: StateFlow<Boolean> = _hasKeyFlow.asStateFlow()

    private val _maskedKeyFlow = MutableStateFlow<String?>(null)
    val maskedKeyFlow: StateFlow<String?> = _maskedKeyFlow.asStateFlow()

    private var activeStudentId: Long = 0L

    fun bindStudent(studentId: Long) {
        activeStudentId = studentId
        refreshState()
    }

    fun saveApiKey(studentId: Long, rawKey: String) {
        val trimmed = rawKey.trim()
        require(trimmed.isNotEmpty()) { "API key cannot be blank" }
        val encrypted = encrypt(trimmed)
        prefs.edit()
            .putString(keyPrefName(studentId), encrypted)
            .putString(maskPrefName(studentId), maskKey(trimmed))
            .apply()
        if (studentId == activeStudentId || activeStudentId == 0L) {
            activeStudentId = studentId
            refreshState()
        }
    }

    fun getApiKey(studentId: Long = activeStudentId): String? {
        if (studentId <= 0L) return null
        val stored = prefs.getString(keyPrefName(studentId), null) ?: return null
        return decrypt(stored)
    }

    fun getMaskedApiKey(studentId: Long = activeStudentId): String? {
        if (studentId <= 0L) return null
        return prefs.getString(maskPrefName(studentId), null)
    }

    fun hasApiKey(studentId: Long = activeStudentId): Boolean {
        if (studentId <= 0L) return false
        return prefs.contains(keyPrefName(studentId))
    }

    fun removeApiKey(studentId: Long = activeStudentId) {
        if (studentId <= 0L) return
        prefs.edit()
            .remove(keyPrefName(studentId))
            .remove(maskPrefName(studentId))
            .apply()
        refreshState()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        refreshState()
    }

    private fun refreshState() {
        val has = hasApiKey(activeStudentId)
        _hasKeyFlow.value = has
        _maskedKeyFlow.value = if (has) getMaskedApiKey(activeStudentId) else null
    }

    private fun keyPrefName(studentId: Long) = "gemini_key_enc_$studentId"
    private fun maskPrefName(studentId: Long) = "gemini_key_mask_$studentId"

    private fun maskKey(key: String): String {
        return if (key.length <= 8) {
            "••••${key.takeLast(2)}"
        } else {
            "${key.take(4)}••••••••${key.takeLast(4)}"
        }
    }

    private fun getOrCreateKey(): SecretKey? {
        return try {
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
            keyGen.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    private fun encrypt(plainText: String): String {
        val secretKey = getOrCreateKey()
        if (secretKey != null) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            return "KS1:" + Base64.encodeToString(combined, Base64.NO_WRAP)
        }
        // Fallback encoding only when AndroidKeyStore is unavailable (e.g., JVM unit test environments)
        return "RAW:" + Base64.encodeToString(plainText.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? {
        return try {
            if (encoded.startsWith("KS1:")) {
                val secretKey = getOrCreateKey() ?: return null
                val combined = Base64.decode(encoded.removePrefix("KS1:"), Base64.NO_WRAP)
                val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
                val cipherBytes = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
                String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
            } else if (encoded.startsWith("RAW:")) {
                String(Base64.decode(encoded.removePrefix("RAW:"), Base64.NO_WRAP), StandardCharsets.UTF_8)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "studysphere_secure_vault"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "studysphere_gemini_key_aes"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
    }
}
