package com.example.notebookia._4_Veri_Ve_Senkronizasyon
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import com.example.notebookia._3_Yapay_Zeka_Sistemi.*
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
/**
 * Encrypts user-supplied AI API keys locally using Android Keystore (AES-256-GCM)
 * before persisting in private SharedPreferences. Plaintext keys are never written to disk.
 */
internal class GuvenliAnahtarKasasi(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    suspend fun loadActiveConfig(): AiProviderConfig = withContext(Dispatchers.IO) {
        val activeName = prefs.getString(KEY_ACTIVE_PROVIDER, AiProviderType.GEMINI.name)
        val provider = AiProviderType.entries.firstOrNull { it.name == activeName } ?: AiProviderType.GEMINI
        loadProviderConfig(provider)
    }
    suspend fun loadProviderConfig(provider: AiProviderType): AiProviderConfig = withContext(Dispatchers.IO) {
        val prefix = provider.name
        val encryptedKey = prefs.getString("${prefix}_api_key", null)
        val decryptedKey = encryptedKey?.let(::decryptString).orEmpty()
        val modelId = prefs.getString("${prefix}_model", null)
            ?.takeIf { it.isNotBlank() }
            ?: provider.recommendedModels.first()
        val customBaseUrl = prefs.getString("${prefix}_base_url", null)
            ?.takeIf { it.isNotBlank() }
            ?: provider.defaultBaseUrl
        val customVision = prefs.getBoolean("${prefix}_vision", provider.supportsVisionByDefault)
        val verifiedAt = prefs.getLong("${prefix}_verified_at", 0L).takeIf { it > 0L }
        AiProviderConfig(
            provider = provider,
            apiKey = decryptedKey,
            modelId = modelId,
            customBaseUrl = customBaseUrl,
            customSupportsVision = customVision,
            lastVerifiedAtMillis = verifiedAt,
        )
    }
    suspend fun saveConfig(config: AiProviderConfig) = withContext(Dispatchers.IO) {
        val trimmedKey = config.apiKey.trim()
        val encryptedKey = if (trimmedKey.isNotEmpty()) encryptString(trimmedKey) else ""
        val prefix = config.provider.name
        prefs.edit {
            putString(KEY_ACTIVE_PROVIDER, config.provider.name)
            putString("${prefix}_api_key", encryptedKey)
            putString("${prefix}_model", config.modelId.trim().ifBlank { config.provider.recommendedModels.first() })
            putString("${prefix}_base_url", config.customBaseUrl.trim().ifBlank { config.provider.defaultBaseUrl })
            putBoolean("${prefix}_vision", config.customSupportsVision)
            if (config.lastVerifiedAtMillis != null) {
                putLong("${prefix}_verified_at", config.lastVerifiedAtMillis)
            } else {
                remove("${prefix}_verified_at")
            }
        }
    }
    suspend fun clearProvider(provider: AiProviderType) = withContext(Dispatchers.IO) {
        val prefix = provider.name
        prefs.edit {
            remove("${prefix}_api_key")
            remove("${prefix}_verified_at")
        }
    }
    suspend fun configuredProviders(): Set<AiProviderType> = withContext(Dispatchers.IO) {
        AiProviderType.entries.filter { provider ->
            !prefs.getString("${provider.name}_api_key", null).isNullOrBlank()
        }.toSet()
    }
    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
    private fun encryptString(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + ciphertext.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }
    private fun decryptString(encoded: String): String? = runCatching {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size < 16) return null
        val ivLen = combined[0].toInt() and 0xFF
        if (ivLen !in 12..16 || combined.size <= 1 + ivLen) return null
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrNull()
    private companion object {
        const val PREFS_NAME = "notebookia_ai_credentials_v1"
        const val KEY_ACTIVE_PROVIDER = "active_provider"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "NotebookIA_AiKeyStore_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
