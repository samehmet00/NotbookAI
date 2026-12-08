package com.example.notebookia._4_Veri_Ve_Senkronizasyon
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
/**
 * Local cache manager for imported documents (PDF, Word, etc.).
 *
 * External content URIs (from file pickers or intents) frequently lose persistable
 * read permissions when the activity finishes or the system revokes transient grants.
 * Caching the document locally on first open guarantees that reopening an edited
 * PDF or Word file NEVER fails or shows a blank page.
 */
internal object DocumentCache {
    private const val TAG = "DocumentCache"
    private const val CACHE_DIR = "cached_documents"
    private fun getStorageDir(context: Context): File {
        val dir = File(context.filesDir, CACHE_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }
    fun getCacheKey(uri: Uri): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(uri.toString().toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }
    fun getCachedFile(context: Context, uri: Uri): File {
        val key = getCacheKey(uri)
        return File(getStorageDir(context), "$key.bin")
    }
    fun isCached(context: Context, uri: Uri): Boolean {
        val file = getCachedFile(context, uri)
        return file.exists() && file.length() > 0
    }
    suspend fun cacheFileLocally(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val targetFile = getCachedFile(context, uri)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            targetFile.exists() && targetFile.length() > 0
        } catch (e: Exception) {
            Log.w(TAG, "Failed to cache document locally for $uri", e)
            false
        }
    }
    fun openInputStream(context: Context, uri: Uri): InputStream? {
        // Try content resolver first
        try {
            val stream = context.contentResolver.openInputStream(uri)
            if (stream != null) return stream
        } catch (e: Exception) {
            Log.w(TAG, "ContentResolver.openInputStream failed for $uri, falling back to cache", e)
        }
        // Fall back to local cached copy
        val cached = getCachedFile(context, uri)
        if (cached.exists() && cached.length() > 0) {
            return try {
                FileInputStream(cached)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read cached file for $uri", e)
                null
            }
        }
        return null
    }
    fun openFileDescriptor(context: Context, uri: Uri): ParcelFileDescriptor? {
        // Try content resolver first
        try {
            val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            if (descriptor != null) return descriptor
        } catch (e: Exception) {
            Log.w(TAG, "ContentResolver.openFileDescriptor failed for $uri, falling back to cache", e)
        }
        // Fall back to local cached copy
        val cached = getCachedFile(context, uri)
        if (cached.exists() && cached.length() > 0) {
            return try {
                ParcelFileDescriptor.open(cached, ParcelFileDescriptor.MODE_READ_ONLY)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to open descriptor on cached file for $uri", e)
                null
            }
        }
        return null
    }
}
