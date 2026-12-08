package com.example.notebookia._4_Veri_Ve_Senkronizasyon
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
/** Ana sayfada listelenen, uygulamada açılmış PDF belgesinin yerel kaydıdır. */
internal data class RecentPdf(
    val uri: String,
    val title: String,
    val openedAtMillis: Long,
    val documentDateMillis: Long = openedAtMillis,
    val format: DocumentFormat = DocumentFormat.PDF,
)
internal class SonBelgelerDeposu(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val resolver: ContentResolver = appContext.contentResolver
    suspend fun load(): List<RecentPdf> = withContext(Dispatchers.IO) {
        val persistedUris = resolver.persistedUriPermissions
            .asSequence()
            .filter { it.isReadPermission }
            .map { it.uri.toString() }
            .toSet()
        val count = preferences.getInt(KEY_COUNT, 0).coerceIn(0, MAX_RECENTS)
        val valid = (0 until count).mapNotNull { index ->
            val uri = preferences.getString(key(index, "uri"), null) ?: return@mapNotNull null
            val parsedUri = runCatching { Uri.parse(uri) }.getOrNull() ?: return@mapNotNull null
            val formatName = preferences.getString(key(index, "format"), DocumentFormat.PDF.name)
            if (formatName != DocumentFormat.PDF.name) return@mapNotNull null
            val accessible = uri in persistedUris || DocumentCache.isCached(appContext, parsedUri)
            if (!accessible) return@mapNotNull null
            val title = preferences.getString(key(index, "title"), null) ?: "PDF Belgesi"
            val openedAt = preferences.getLong(key(index, "opened"), 0L)
            val documentDate = preferences.getLong(key(index, "document_date"), openedAt)
            RecentPdf(
                uri = uri,
                title = title,
                openedAtMillis = openedAt,
                documentDateMillis = documentDate,
                format = DocumentFormat.PDF,
            )
        }
        if (valid.size != count) save(valid)
        valid
    }
    suspend fun add(
        uri: Uri,
        title: String,
        documentDateMillis: Long = System.currentTimeMillis(),
    ): List<RecentPdf> = withContext(Dispatchers.IO) {
        val uriString = uri.toString()
        val updated = (
            listOf(
                RecentPdf(
                    uri = uriString,
                    title = title,
                    openedAtMillis = System.currentTimeMillis(),
                    documentDateMillis = documentDateMillis,
                ),
            ) +
                load().filterNot { it.uri == uriString }
            ).take(MAX_RECENTS)
        save(updated)
        updated
    }
    suspend fun remove(uriString: String): List<RecentPdf> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            resolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        runCatching {
            DocumentCache.getCachedFile(appContext, Uri.parse(uriString)).delete()
        }
        val updated = load().filterNot { it.uri == uriString }
        save(updated)
        updated
    }
    private fun save(items: List<RecentPdf>) {
        preferences.edit {
            clear()
            putInt(KEY_COUNT, items.size)
            items.forEachIndexed { index, item ->
                putString(key(index, "uri"), item.uri)
                putString(key(index, "title"), item.title)
                putLong(key(index, "opened"), item.openedAtMillis)
                putLong(key(index, "document_date"), item.documentDateMillis)
                putString(key(index, "format"), item.format.name)
            }
        }
    }
    private fun key(index: Int, field: String): String =
        String.format(Locale.ROOT, "recent_%02d_%s", index, field)
    private companion object {
        const val PREFERENCES_NAME = "recent_pdf_files"
        const val KEY_COUNT = "count"
        const val MAX_RECENTS = 20
    }
}
