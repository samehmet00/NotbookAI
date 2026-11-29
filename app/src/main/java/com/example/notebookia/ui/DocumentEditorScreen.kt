package com.example.notebookia.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import com.example.notebookia.data.document.DocumentFormat
import com.example.notebookia.data.document.DocumentIO
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class EditorRibbonTab(val label: String) {
    HOME("Giriş"),
    INSERT("Ekle"),
    REVIEW("Gözden geçir"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentEditorScreen(
    sessionId: String,
    initialFormat: DocumentFormat,
    initialTitle: String,
    documentUri: Uri?,
    isForm: Boolean,
    onBack: () -> Unit,
    onDocumentSaved: (Uri, String, DocumentFormat) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val draft = remember(sessionId, context) {
        val owner = context.findViewModelStoreOwner()
            ?: error("Belge düzenleyici bir Activity içinde çalışmalı.")
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(DocumentDraftViewModel::class.java))
                @Suppress("UNCHECKED_CAST")
                return DocumentDraftViewModel() as T
            }
        }
        ViewModelProvider(owner, factory).get("document-$sessionId", DocumentDraftViewModel::class.java).apply {
            initialize(initialFormat, initialTitle)
        }
    }

    var isLoading by remember(documentUri) {
        mutableStateOf(documentUri != null && draft.loadedUri != documentUri.toString())
    }
    var errorMessage by rememberSaveable(sessionId) { mutableStateOf<String?>(null) }
    var showOfficeFormatWarning by rememberSaveable(sessionId) { mutableStateOf(false) }
    var showExitDialog by rememberSaveable(sessionId) { mutableStateOf(false) }
    var exitAfterSaving by rememberSaveable(sessionId) { mutableStateOf(false) }
    var showExportMenu by rememberSaveable(sessionId) { mutableStateOf(false) }
    var selectedTab by rememberSaveable(sessionId) { mutableStateOf(EditorRibbonTab.HOME) }

    val formMode = isForm && documentUri == null
    val currentText = if (formMode) draft.formContent() else draft.content
    val isDirty = draft.title != draft.savedTitle ||
        currentText != draft.savedContent ||
        draft.format != draft.savedFormat ||
        draft.fontSize != draft.savedFontSize ||
        draft.bold != draft.savedBold

    LaunchedEffect(documentUri) {
        if (documentUri != null) {
            if (draft.loadedUri != documentUri.toString()) {
                runCatching { DocumentIO.read(context, documentUri, draft.title) }
                    .onSuccess { loaded ->
                        draft.load(loaded, documentUri.toString())
                        showOfficeFormatWarning = loaded.format == DocumentFormat.WORD ||
                            loaded.format == DocumentFormat.SPREADSHEET
                    }
                    .onFailure { errorMessage = it.message ?: "Belge açılamadı." }
            }
            isLoading = false
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && uri != null) {
            scope.launch {
                    if (documentUri != null && uri.toString() == documentUri.toString()) {
                        errorMessage = "Kaynak dosya korunuyor. Farklı adla yeni bir dosya seçin."
                        exitAfterSaving = false
                        return@launch
                    }
                    draft.isSaving = true
                    errorMessage = null
                    val text = draft.formContent().takeIf { formMode } ?: draft.content
                    val targetFormat = draft.pendingFormat
                    val outcome = runCatching {
                        DocumentIO.write(
                            resolver = context.contentResolver,
                            uri = uri,
                            format = targetFormat,
                            title = draft.title,
                            content = text,
                            fontSize = draft.fontSize,
                            bold = draft.bold,
                        )
                    }
                    outcome.onSuccess {
                        draft.markSaved(text, targetFormat)
                        onDocumentSaved(uri, draft.title, targetFormat)
                        if (exitAfterSaving) onBack()
                        exitAfterSaving = false
                    }.onFailure {
                        errorMessage = it.message ?: "Belge kaydedilemedi."
                        exitAfterSaving = false
                    }
                    draft.isSaving = false
            }
        } else {
            exitAfterSaving = false
        }
    }

    fun requestExport(targetFormat: DocumentFormat) {
        draft.pendingFormat = targetFormat
        val fileName = draft.title.ifBlank { "Yeni belge" } + " - NotebookIA." + targetFormat.extension
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = targetFormat.mimeType
            putExtra(Intent.EXTRA_TITLE, fileName)
        }
        exportLauncher.launch(intent)
    }

    fun save() = requestExport(draft.format)

    fun leave() {
        if (isDirty) showExitDialog = true else onBack()
    }

    BackHandler(enabled = true) { leave() }

    if (showOfficeFormatWarning) {
        AlertDialog(
            onDismissRequest = { showOfficeFormatWarning = false },
            title = { Text("Belge biçimi hakkında") },
            text = {
                Text(
                    if (draft.format == DocumentFormat.WORD) {
                        "DOCX içeriği düzenlenebilir metne aktarılır. Sayfa düzeni, resimler ve gelişmiş biçimlendirme korunmaz."
                    } else {
                        "XLSX içeriği düzenlenebilir tablo metnine aktarılır. Bu sürüm ilk sayfayı açar; biçimler, diğer sayfalar ve formüller korunmaz."
                    } + " Dışa aktarma yeni bir dosya oluşturur; kaynak dosyanız korunur."
                )
            },
            confirmButton = {
                TextButton(onClick = { showOfficeFormatWarning = false }) { Text("Anladım") }
            },
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Değişiklikler kaydedilmedi") },
            text = { Text("Belgeden çıkmadan önce kaydetmek ister misiniz?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        exitAfterSaving = true
                        save()
                    },
                ) { Text("Kaydet") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showExitDialog = false
                            onBack()
                        },
                    ) { Text("At") }
                    TextButton(onClick = { showExitDialog = false }) { Text("Vazgeç") }
                }
            },
        )
    }

    Scaffold(
        containerColor = Color(0xFFF0F2F5),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Belge düzenleyici", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (isDirty) "Kaydedilmemiş değişiklikler" else draft.format.label + " · Bu cihazda",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = { leave() }) {
                        Text("‹", fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                actions = {
                    TextButton(
                        onClick = { save() },
                        enabled = !draft.isSaving && !isLoading,
                    ) {
                        Text(if (draft.isSaving) "Kaydediliyor" else "Kaydet")
                    }
                    Box {
                        TextButton(
                            onClick = { showExportMenu = true },
                            enabled = !draft.isSaving && !isLoading,
                        ) { Text("Dışa aktar") }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false },
                        ) {
                            DocumentFormat.entries.forEach { target ->
                                DropdownMenuItem(
                                    text = { Text(target.label) },
                                    onClick = {
                                        showExportMenu = false
                                        requestExport(target)
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets),
        ) {
            // Pinned Word-style top ribbon
            Surface(
                color = Color.White,
                shadowElevation = 2.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EditorRibbonTab.entries.forEach { tab ->
                            val active = selectedTab == tab
                            TextButton(onClick = { selectedTab = tab }) {
                                Text(
                                    tab.label,
                                    color = if (active) Color(0xFF185ABD)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                    androidx.compose.material3.HorizontalDivider(color = Color(0xFFE1E6EE))
                    when (selectedTab) {
                        EditorRibbonTab.HOME -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(onClick = {
                                draft.bold = !draft.bold
                            }) {
                                Text(if (draft.bold) "B · Kalın" else "B")
                            }
                            OutlinedButton(onClick = {
                                draft.fontSize = (draft.fontSize - 2).coerceAtLeast(12)
                            }) { Text("A−") }
                            Text(draft.fontSize.toString() + " pt", style = MaterialTheme.typography.labelLarge)
                            OutlinedButton(onClick = {
                                draft.fontSize = (draft.fontSize + 2).coerceAtMost(24)
                            }) { Text("A+") }
                            Text(
                                currentText.length.toString() + " karakter",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        EditorRibbonTab.INSERT -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(onClick = {
                                draft.append("\nTarih: " + SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(Date()))
                            }) { Text("Tarih ekle") }
                            OutlinedButton(onClick = { draft.append("\n• ") }) { Text("Madde işareti") }
                            OutlinedButton(onClick = { draft.append("\n\nİmza: __________________") }) { Text("İmza alanı") }
                        }

                        EditorRibbonTab.REVIEW -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val words = currentText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                            Text(
                                "$words kelime  ·  ${currentText.lineSequence().count()} satır  ·  ${currentText.length} karakter",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    androidx.compose.material3.HorizontalDivider(color = Color(0xFFE1E6EE))
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { draft.title = it.take(120) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Dosya adı") },
                        singleLine = true,
                    )

                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(380.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (formMode) {
                    FormPage(draft = draft)
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE1E5E9)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 26.dp, vertical = 24.dp)) {
                            Text(
                                draft.title.ifBlank { "Adsız belge" },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFF243748),
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(12.dp))
                            BasicTextField(
                                value = draft.content,
                                onValueChange = { draft.content = it.take(1_000_000) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 560.dp)
                                    .padding(top = 4.dp),
                                textStyle = TextStyle(
                                    color = Color(0xFF202B35),
                                    fontSize = draft.fontSize.sp,
                                    fontWeight = if (draft.bold) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = if (
                                        draft.format == DocumentFormat.SPREADSHEET ||
                                        draft.format == DocumentFormat.CSV
                                    ) FontFamily.Monospace else FontFamily.Default,
                                    lineHeight = (draft.fontSize + 9).sp,
                                ),
                                decorationBox = { inner ->
                                    if (draft.content.isEmpty()) {
                                        Text(
                                            if (draft.format == DocumentFormat.SPREADSHEET || draft.format == DocumentFormat.CSV)
                                                "Hücreleri sekmeyle, satırları yeni satırla ayırın."
                                            else "Buraya yazmaya başlayın…",
                                            color = Color(0xFF8B98A4),
                                        )
                                    }
                                    inner()
                                },
                            )
                        }
                    }
                }

                errorMessage?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error)
                }

                if (draft.format == DocumentFormat.WORD || draft.format == DocumentFormat.SPREADSHEET) {
                    Text(
                        if (draft.format == DocumentFormat.WORD)
                            "Bu temel düzenleyici metin odaklı DOCX dosyalarını açar. Görseller ve gelişmiş Word biçimlendirmesi korunmayabilir."
                        else "Excel içe aktarımında ilk sayfanın değerleri alınır; formüller ve gelişmiş hücre biçimleri düzenlenmez.",
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFE6EBF0),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (draft.format == DocumentFormat.SPREADSHEET || draft.format == DocumentFormat.CSV)
                                currentText.lineSequence().count().toString() + " satır · " + draft.format.label
                            else currentText.length.toString() + " karakter · " + draft.format.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF506273),
                        )
                        Spacer(Modifier.weight(1f))
                        if (!draft.isSaving) {
                            Button(onClick = { save() }) { Text("Kaydet") }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun FormPage(draft: DocumentDraftViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE1E5E9)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Form", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("Kişisel bilgiler", style = MaterialTheme.typography.titleMedium, color = Color(0xFF31536B))
            OutlinedTextField(draft.fullName, { draft.fullName = it }, label = { Text("Ad soyad") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(draft.email, { draft.email = it }, label = { Text("E-posta") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(draft.date, { draft.date = it }, label = { Text("Tarih") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("Açıklama", style = MaterialTheme.typography.titleMedium, color = Color(0xFF31536B))
            OutlinedTextField(draft.subject, { draft.subject = it }, label = { Text("Konu") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(draft.details, { draft.details = it }, label = { Text("Detaylar") }, modifier = Modifier.fillMaxWidth(), minLines = 5)
        }
    }
}

private class DocumentDraftViewModel : ViewModel() {
    var title by mutableStateOf("")
    var format by mutableStateOf(DocumentFormat.TEXT)
    var content by mutableStateOf("")
    var savedTitle by mutableStateOf("")
    var savedFormat by mutableStateOf(DocumentFormat.TEXT)
    var savedContent by mutableStateOf("")
    var fontSize by mutableStateOf(16)
    var savedFontSize by mutableStateOf(16)
    var bold by mutableStateOf(false)
    var savedBold by mutableStateOf(false)
    var fullName by mutableStateOf("")
    var email by mutableStateOf("")
    var date by mutableStateOf("")
    var subject by mutableStateOf("")
    var details by mutableStateOf("")
    var pendingFormat by mutableStateOf(DocumentFormat.TEXT)
    var isSaving by mutableStateOf(false)
    var loadedUri by mutableStateOf<String?>(null)
        private set
    private var initialized = false

    fun initialize(initialFormat: DocumentFormat, initialTitle: String) {
        if (initialized) return
        initialized = true
        format = initialFormat
        pendingFormat = initialFormat
        title = initialTitle.substringBeforeLast('.', initialTitle).ifBlank { "Yeni belge" }
        savedTitle = title
        savedFormat = format
    }

    fun load(document: com.example.notebookia.data.document.EditableDocument, uri: String) {
        title = document.title.substringBeforeLast('.', document.title)
        format = document.format
        content = document.content
        savedTitle = title
        savedFormat = format
        savedContent = content
        loadedUri = uri
    }

    fun append(value: String) {
        content += value
    }

    fun formContent(): String = listOf(
        "FORM",
        "Ad Soyad: $fullName",
        "E-posta: $email",
        "Tarih: $date",
        "Konu: $subject",
        "Açıklama: $details",
    ).joinToString("\n")

    fun markSaved(text: String, targetFormat: DocumentFormat) {
        format = targetFormat
        pendingFormat = targetFormat
        content = text
        savedContent = text
        savedTitle = title
        savedFormat = targetFormat
        savedFontSize = fontSize
        savedBold = bold
    }
}

private fun Context.findViewModelStoreOwner(): ViewModelStoreOwner? {
    var current: Context = this
    while (true) {
        if (current is ViewModelStoreOwner) return current
        if (current !is ContextWrapper) return null
        current = current.baseContext
    }
}
