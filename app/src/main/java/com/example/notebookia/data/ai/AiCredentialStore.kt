package com.example.notebookia.data.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal enum class AiProvider(
    val storageKey: String,
    val displayName: String,
) {
    GEMINI("gemini", "Gemini"),
    OPENAI("openai", "OpenAI"),
    GROQ("groq", "Groq"),
}

/**
 * Stores provider credentials encrypted with an Android Keystore AES-GCM key.
 *
 * The encrypted file lives in noBackupFilesDir, so a device backup cannot restore
 * ciphertext without its device-bound Keystore key.
 */
internal class AiCredentialStore(context: Context) {
    private val file = File(context.applicationContext.noBackupFilesDir, FILE_NAME)
    private val atomicFile = AtomicFile(file)
    private val lock = Any()

    suspend fun hasCredential(provider: AiProvider): Boolean = withContext(Dispatchers.IO) {
        synchronized(lock) {
            readCredentials().containsKey(provider)
        }
    }

    suspend fun saveCredential(provider: AiProvider, credential: String) {
        val normalizedCredential = credential.trim()
        require(normalizedCredential.isNotEmpty()) { "Credential must not be empty." }
        require(normalizedCredential.length <= MAX_CREDENTIAL_LENGTH) {
            "Credential is too long."
        }
        require(normalizedCredential.none { it.isISOControl() }) {
            "Credential contains unsupported control characters."
        }

        withContext(Dispatchers.IO) {
            synchronized(lock) {
                val credentials = readCredentials()
                credentials[provider] = normalizedCredential
                writeCredentials(credentials)
            }
        }
    }

    suspend fun removeCredential(provider: AiProvider) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val credentials = readCredentials()
            credentials.remove(provider)
            if (credentials.isEmpty()) {
                atomicFile.delete()
                deleteKey()
            } else {
                writeCredentials(credentials)
            }
        }
    }

    private fun readCredentials(): MutableMap<AiProvider, String> {
        val backupFile = File(file.path + BACKUP_SUFFIX)
        if (!file.exists() && !backupFile.exists()) return mutableMapOf()

        val sealedBytes = try {
            atomicFile.openRead().use(::readBounded)
        } catch (_: FileNotFoundException) {
            return mutableMapOf()
        }

        val plaintext = decrypt(sealedBytes)
        val json = try {
            JSONObject(String(plaintext, StandardCharsets.UTF_8))
        } catch (exception: JSONException) {
            throw GeneralSecurityException("Credential store data is invalid.", exception)
        }

        return AiProvider.entries.mapNotNull { provider ->
            if (!json.has(provider.storageKey)) return@mapNotNull null
            val value = json.optString(provider.storageKey, "")
            if (value.isBlank()) null else provider to value
        }.toMap().toMutableMap()
    }

    private fun writeCredentials(credentials: Map<AiProvider, String>) {
        val json = JSONObject()
        credentials.forEach { (provider, credential) ->
            json.put(provider.storageKey, credential)
        }
        val plaintext = json.toString().toByteArray(StandardCharsets.UTF_8)
        if (plaintext.size > MAX_PLAINTEXT_BYTES) {
            throw IOException("Credential store exceeds the size limit.")
        }

        val sealedBytes = encrypt(plaintext)
        var output: FileOutputStream? = null
        try {
            output = atomicFile.startWrite()
            output.write(sealedBytes)
            output.fd.sync()
            atomicFile.finishWrite(output)
            output = null
        } finally {
            output?.let(atomicFile::failWrite)
        }
    }

    private fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        cipher.updateAAD(ADDITIONAL_AUTHENTICATED_DATA)
        val encrypted = cipher.doFinal(plaintext)
        val iv = cipher.iv
        if (iv.size != GCM_IV_BYTES) {
            throw GeneralSecurityException("Unexpected encryption IV size.")
        }

        return ByteBuffer.allocate(HEADER_BYTES + iv.size + encrypted.size)
            .put(FORMAT_VERSION)
            .put(iv.size.toByte())
            .put(iv)
            .put(encrypted)
            .array()
    }

    private fun decrypt(sealedBytes: ByteArray): ByteArray {
        if (sealedBytes.size < (HEADER_BYTES + GCM_IV_BYTES + GCM_TAG_BYTES)) {
            throw GeneralSecurityException("Credential store data is truncated.")
        }
        if (sealedBytes[0] != FORMAT_VERSION) {
            throw GeneralSecurityException("Credential store version is unsupported.")
        }

        val ivSize = sealedBytes[1].toInt() and 0xFF
        if (ivSize != GCM_IV_BYTES) {
            throw GeneralSecurityException("Credential store IV is invalid.")
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        val ivStart = HEADER_BYTES
        val ciphertextStart = ivStart + ivSize
        val iv = sealedBytes.copyOfRange(ivStart, ciphertextStart)
        val ciphertext = sealedBytes.copyOfRange(ciphertextStart, sealedBytes.size)
        cipher.init(Cipher.DECRYPT_MODE, getExistingKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(ADDITIONAL_AUTHENTICATED_DATA)
        return cipher.doFinal(ciphertext)
    }

    private fun readBounded(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(4_096)
        var totalBytes = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            totalBytes += count
            if (totalBytes > MAX_ENCRYPTED_BYTES) {
                throw IOException("Credential store exceeds the size limit.")
            }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = loadKeyStore()
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEY_STORE,
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private fun getExistingKey(): SecretKey {
        return (loadKeyStore().getKey(KEY_ALIAS, null) as? SecretKey)
            ?: throw GeneralSecurityException("Credential encryption key is unavailable.")
    }

    private fun deleteKey() {
        val keyStore = loadKeyStore()
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private fun loadKeyStore(): KeyStore {
        return KeyStore.getInstance(ANDROID_KEY_STORE).apply {
            load(null)
        }
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val BACKUP_SUFFIX = ".bak"
        const val FILE_NAME = "ai-credentials.bin"
        const val FORMAT_VERSION: Byte = 1
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
        const val GCM_TAG_BYTES = GCM_TAG_BITS / 8
        const val HEADER_BYTES = 2
        const val KEY_ALIAS = "notebookia.ai.credentials.v1"
        const val KEY_SIZE_BITS = 256
        const val MAX_CREDENTIAL_LENGTH = 4_096
        const val MAX_ENCRYPTED_BYTES = 33 * 1_024
        const val MAX_PLAINTEXT_BYTES = 32 * 1_024
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        val ADDITIONAL_AUTHENTICATED_DATA =
            "com.example.notebookia.ai.credentials:v1".toByteArray(StandardCharsets.UTF_8)
    }
}
