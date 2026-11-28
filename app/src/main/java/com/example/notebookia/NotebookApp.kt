package com.example.notebookia

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.notebookia.data.document.DocumentFormat
import com.example.notebookia.ui.DocumentEditorScreen
import com.example.notebookia.ui.ink.HomeScreen
import com.example.notebookia.ui.ink.InkPlaygroundScreen
import com.example.notebookia.ui.ink.PaperStyle
import com.example.notebookia.ui.ink.RecentPdfStore
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
private data object HomeRoute : NavKey

@Serializable
private data class EditorRoute(
    val sessionId: String,
    val paperStyleName: String,
    val documentUri: String?,
) : NavKey

@Serializable
private data class DocumentRoute(
    val sessionId: String,
    val title: String,
    val formatName: String,
    val documentUri: String?,
    val isForm: Boolean,
) : NavKey

@Composable
fun NotebookApp() {
    val backStack = rememberNavBackStack(HomeRoute)
    val context = LocalContext.current
    val recentStore = remember(context) { RecentPdfStore(context.applicationContext) }
    var recentPdfs by remember { mutableStateOf(recentStore.load()) }
    val activeKey = backStack.lastOrNull()
    val isEditor = activeKey is EditorRoute || activeKey is DocumentRoute
    val protectsFile = when (activeKey) {
        is EditorRoute -> activeKey.documentUri != null
        is DocumentRoute -> activeKey.documentUri != null
        else -> false
    }

    SideEffect {
        (context as? MainActivity)?.setWindowMode(
            editorMode = isEditor,
            protectDocument = protectsFile,
        )
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = { key ->
            when (key) {
                is HomeRoute -> NavEntry(key) {
                    HomeScreen(
                        recentPdfs = recentPdfs,
                        onCreateDocument = { template ->
                            backStack.add(
                                EditorRoute(
                                    sessionId = UUID.randomUUID().toString(),
                                    paperStyleName = template.paperStyle.name,
                                    documentUri = null,
                                ),
                            )
                        },
                        onCreateEditable = { format, isForm ->
                            backStack.add(
                                DocumentRoute(
                                    sessionId = UUID.randomUUID().toString(),
                                    title = if (isForm) "Yeni form" else "Yeni " + format.label,
                                    formatName = format.name,
                                    documentUri = null,
                                    isForm = isForm,
                                ),
                            )
                        },
                        onOpenFile = { uri, title, format, canReopen ->
                            if (canReopen) recentPdfs = recentStore.add(uri, title, format)
                            if (format == DocumentFormat.PDF) {
                                backStack.add(
                                    EditorRoute(
                                        sessionId = UUID.randomUUID().toString(),
                                        paperStyleName = PaperStyle.BLANK.name,
                                        documentUri = uri.toString(),
                                    ),
                                )
                            } else {
                                backStack.add(
                                    DocumentRoute(
                                        sessionId = UUID.randomUUID().toString(),
                                        title = title,
                                        formatName = format.name,
                                        documentUri = uri.toString(),
                                        isForm = false,
                                    ),
                                )
                            }
                        },
                        onOpenRecent = { recent ->
                            if (recent.format == DocumentFormat.PDF) {
                                backStack.add(
                                    EditorRoute(
                                        sessionId = UUID.randomUUID().toString(),
                                        paperStyleName = PaperStyle.BLANK.name,
                                        documentUri = recent.uri,
                                    ),
                                )
                            } else {
                                backStack.add(
                                    DocumentRoute(
                                        sessionId = UUID.randomUUID().toString(),
                                        title = recent.title,
                                        formatName = recent.format.name,
                                        documentUri = recent.uri,
                                        isForm = false,
                                    ),
                                )
                            }
                        },
                    )
                }

                is EditorRoute -> NavEntry(key) {
                    val style = PaperStyle.entries.firstOrNull { it.name == key.paperStyleName }
                        ?: PaperStyle.DOT
                    InkPlaygroundScreen(
                        initialPaperStyle = style,
                        documentUri = key.documentUri?.let(Uri::parse),
                        onBack = { backStack.removeLastOrNull() },
                    )
                }

                is DocumentRoute -> NavEntry(key) {
                    val format = DocumentFormat.entries.firstOrNull { it.name == key.formatName }
                        ?: DocumentFormat.TEXT
                    DocumentEditorScreen(
                        sessionId = key.sessionId,
                        initialFormat = format,
                        initialTitle = key.title,
                        documentUri = key.documentUri?.let(Uri::parse),
                        isForm = key.isForm,
                        onBack = { backStack.removeLastOrNull() },
                        onDocumentSaved = { uri, title, savedFormat ->
                            val canReopen = runCatching {
                                context.contentResolver.takePersistableUriPermission(
                                    uri,
                                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                )
                            }.isSuccess
                            if (canReopen) recentPdfs = recentStore.add(uri, title, savedFormat)
                        },
                    )
                }

                else -> error("Unknown navigation key: $key")
            }
        },
    )
}
