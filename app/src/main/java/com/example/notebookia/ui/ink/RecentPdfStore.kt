package com.example.notebookia.ui.ink

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.edit
import com.example.notebookia.data.document.DocumentFormat
import java.util.Locale

internal class RecentPdfStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val resolver: ContentResolver = context.contentResolver

    fun load(): List<RecentPdf> {
        val persistedUris = resolver.persistedUriPermissions
            .asSequence()
            .filter { it.isReadPermission }
            .map { it.uri.toString() }
            .toSet()
        val count = preferences.getInt(KEY_COUNT, 0).coerceIn(0, MAX_RECENTS)
        val valid = (0 until count).mapNotNull { index ->
            val uri = preferences.getString(key(index, "uri"), null) ?: return@mapNotNull null
            if (uri !in persistedUris) return@mapNotNull null
            val title = preferences.getString(key(index, "title"), null) ?: "PDF belgesi"
            val openedAt = preferences.getLong(key(index, "opened"), 0L)
            val format = runCatching {
                DocumentFormat.valueOf(preferences.getString(key(index, "format"), DocumentFormat.PDF.name)!!)
            }.getOrDefault(DocumentFormat.PDF)
            RecentPdf(uri = uri, title = title, openedAtMillis = openedAt, format = format)
        }
        if (valid.size != count) save(valid)
        return valid
    }

    fun add(uri: Uri, title: String, format: DocumentFormat = DocumentFormat.PDF): List<RecentPdf> {
        val updated = (
                listOf(RecentPdf(uri.toString(), title, System.currentTimeMillis(), format)) +
                        load().filterNot { it.uri == uri.toString() }
                ).take(MAX_RECENTS)
        save(updated)
        return updated
    }

    fun remove(uriString: String): List<RecentPdf> {
        runCatching {
            resolver.releasePersistableUriPermission(
                Uri.parse(uriString),
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val updated = load().filterNot { it.uri == uriString }
        save(updated)
        return updated
    }

    private fun save(items: List<RecentPdf>) {
        preferences.edit {
            clear()
            putInt(KEY_COUNT, items.size)
            items.forEachIndexed { index, item ->
                putString(key(index, "uri"), item.uri)
                putString(key(index, "title"), item.title)
                putLong(key(index, "opened"), item.openedAtMillis)
                putString(key(index, "format"), item.format.name)
            }
        }
    }

    private fun key(index: Int, field: String): String =
        String.format(Locale.ROOT, "recent_%02d_%s", index, field)

    private companion object {
        const val PREFERENCES_NAME = "recent_pdf_files"
        const val KEY_COUNT = "count"
        const val MAX_RECENTS = 12
    }
}