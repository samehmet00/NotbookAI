package com.example.notebookia
import com.example.notebookia._1_Arayuz_Ekranlar.AnaSayfaVeSolMenu.*
import com.example.notebookia._1_Arayuz_Ekranlar.AyarlarEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.HesapVeAyarlarEkrani.HesapEkrani
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.*
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
@Serializable
private data object HomeRoute : NavKey
@Serializable
private data object PrivacyPolicyRoute : NavKey
@Serializable
private data object AccountRoute : NavKey
@Serializable
private data object SettingsRoute : NavKey
@Serializable
private data object AiSettingsRoute : NavKey
@Serializable
private data class EditorRoute(
    val sessionId: String,
    val title: String,
    val paperStyleName: String,
    val documentUri: String?,
    val startInTextMode: Boolean = false,
    val initialContent: String = "",
    val documentFormatName: String? = null,
    val documentDateMillis: Long = System.currentTimeMillis(),
) : NavKey
private fun documentNoteId(uri: String): String =
    "document:" + UUID.nameUUIDFromBytes(uri.toByteArray(Charsets.UTF_8)).toString()
@Composable
fun NotebookApp() {
    val backStack = rememberNavBackStack(HomeRoute)
    val context = LocalContext.current
    val recentStore = remember(context) { SonBelgelerDeposu(context.applicationContext) }
    val noteStore = remember(context) { BelgeVeritabani(context.applicationContext) }
    val accountManager = remember(context) { GoogleHesapYoneticisi(context.applicationContext) }
    val cloudSync = remember(context) { NotBulutSenkronizasyonu(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var accountInfo by remember(accountManager) { mutableStateOf(accountManager.aktifHesap()) }
    var recentPdfs by remember { mutableStateOf(emptyList<RecentPdf>()) }
    var savedNotes by remember { mutableStateOf(emptyList<InkNoteSummary>()) }
    LaunchedEffect(recentStore) { recentPdfs = recentStore.load() }
    LaunchedEffect(noteStore, accountManager, cloudSync) {
        accountInfo = accountManager.aktifHesap()
        if (accountInfo != null) {
            runCatching { cloudSync.tumNotlariEslestir(noteStore) }
        }
        savedNotes = noteStore.listNotes()
    }
    fun rememberRecentDocument(uri: Uri, title: String, documentDateMillis: Long) {
        scope.launch {
            withContext(Dispatchers.IO) {
                // Try taking read+write permission, fall back to read-only persistable permission
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }.recoverCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                // Cache imported file locally so reopening NEVER fails or shows a blank page!
                DocumentCache.cacheFileLocally(context, uri)
            }
            recentPdfs = recentStore.add(uri, title, documentDateMillis)
        }
    }
    val activeKey = backStack.lastOrNull()
    val isEditor = activeKey is EditorRoute
    SideEffect {
        (context as? MainActivity)?.setWindowMode(
            editorMode = isEditor,
            protectDocument = false,
        )
    }
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = { key ->
            when (key) {
                is HomeRoute -> NavEntry(key) {
                    AnaSayfa(
                        recentPdfs = recentPdfs,
                        savedNotes = savedNotes,
                        account = accountInfo,
                        onCreateDocument = { template ->
                            backStack.add(
                                EditorRoute(
                                    sessionId = UUID.randomUUID().toString(),
                                    title = template.title,
                                    paperStyleName = PaperStyle.BLANK.name,
                                    documentUri = null,
                                    startInTextMode = false,
                                    documentDateMillis = System.currentTimeMillis(),
                                ),
                            )
                        },
                        onOpenFile = { uri, title, format, documentDateMillis ->
                            rememberRecentDocument(uri, title, documentDateMillis)
                            when (format) {
                                DocumentFormat.PDF -> backStack.add(
                                    EditorRoute(
                                        sessionId = UUID.randomUUID().toString(),
                                        title = title,
                                        paperStyleName = PaperStyle.DOT.name,
                                        documentUri = uri.toString(),
                                        documentFormatName = DocumentFormat.PDF.name,
                                        documentDateMillis = documentDateMillis,
                                    ),
                                )
                            }
                        },
                        onOpenRecent = { recent ->
                            when (recent.format) {
                                DocumentFormat.PDF -> backStack.add(
                                    EditorRoute(
                                        sessionId = UUID.randomUUID().toString(),
                                        title = recent.title,
                                        paperStyleName = PaperStyle.DOT.name,
                                        documentUri = recent.uri,
                                        documentFormatName = DocumentFormat.PDF.name,
                                        documentDateMillis = recent.documentDateMillis,
                                    ),
                                )
                            }
                        },
                        onOpenNote = { note ->
                            backStack.add(
                                EditorRoute(
                                    sessionId = note.id,
                                    title = note.title,
                                    paperStyleName = note.paperStyleName,
                                    documentUri = null,
                                    documentDateMillis = note.documentDateMillis,
                                ),
                            )
                        },
                        onRemoveRecent = { recent ->
                            scope.launch {
                                recentPdfs = recentStore.remove(recent.uri)
                                noteStore.delete(documentNoteId(recent.uri))
                            }
                        },
                        onDeleteNote = { note ->
                            scope.launch {
                                runCatching {
                                    cloudSync.buluttanSil(note.id)
                                    noteStore.delete(note.id)
                                }.onSuccess { savedNotes = noteStore.listNotes() }
                            }
                        },
                        onOpenPrivacyPolicy = { backStack.add(PrivacyPolicyRoute) },
                        onOpenAccount = { backStack.add(AccountRoute) },
                        onOpenAiSettings = { backStack.add(AiSettingsRoute) },
                        onOpenSettings = { backStack.add(SettingsRoute) },
                    )
                }
                is EditorRoute -> NavEntry(key) {
                    val style = PaperStyle.entries.firstOrNull { it.name == key.paperStyleName }
                        ?: PaperStyle.DOT
                    CizimVeBelgeEkrani(
                        sessionId = key.sessionId,
                        noteId = key.documentUri?.let(::documentNoteId) ?: key.sessionId,
                        initialTitle = key.title,
                        initialPaperStyle = style,
                        documentUri = key.documentUri?.let(Uri::parse),
                        startInTextMode = key.startInTextMode,
                        initialContent = key.initialContent,
                        initialDocumentDateMillis = key.documentDateMillis,
                        documentFormat = key.documentFormatName?.let { name ->
                            DocumentFormat.entries.firstOrNull { it.name == name }
                        },
                        noteStore = noteStore,
                        onNoteSaved = { summary ->
                            scope.launch {
                                savedNotes = noteStore.listNotes()
                                runCatching { cloudSync.esitlenenNotuYukle(noteStore, summary.id) }
                            }
                        },
                        onConvertNoteToPdf = { id ->
                            cloudSync.buluttanSil(id)
                            noteStore.delete(id)
                            savedNotes = noteStore.listNotes()
                            backStack.removeLastOrNull()
                        },
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                is PrivacyPolicyRoute -> NavEntry(key) {
                    GizlilikEkrani(onBack = { backStack.removeLastOrNull() })
                }
                is AccountRoute -> NavEntry(key) {
                    HesapEkrani(
                        noteStore = noteStore,
                        onBack = { backStack.removeLastOrNull() },
                        onOpenAiSettings = { backStack.add(AiSettingsRoute) },
                        onNotesChanged = { scope.launch { savedNotes = noteStore.listNotes() } },
                        onAccountChanged = { accountInfo = it },
                    )
                }
                is SettingsRoute -> NavEntry(key) {
                    UygulamaAyarlarEkrani(
                        onBack = { backStack.removeLastOrNull() },
                        onOpenAccount = { backStack.add(AccountRoute) },
                        onOpenAiSettings = { backStack.add(AiSettingsRoute) },
                        onOpenPrivacy = { backStack.add(PrivacyPolicyRoute) },
                    )
                }
                is AiSettingsRoute -> NavEntry(key) {
                    YapayZekaAyarEkrani(onBack = { backStack.removeLastOrNull() })
                }
                else -> error("Unknown navigation key: $key")
            }
        },
    )
}
