package com.example.notebookia._1_Arayuz_Ekranlar.AnaSayfaVeSolMenu
import com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.Tema.*
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.*
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
private val WordBlue = Color(0xFF185ABD)
private val WordBlueTint = Color(0xFFEBF2FC)
private val PageBackground = Color(0xFFF5F6F8)
private val BorderSubtle = Color(0xFFE1E5EC)
private val TextPrimary = Color(0xFF1B2430)
private val TextSecondary = Color(0xFF5E6B7A)
private val TextMuted = Color(0xFF8792A0)
internal data class HomeTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val paperStyle: PaperStyle,
    val accent: Color,
)
internal val homeTemplates = listOf(
    HomeTemplate("blank", "Boş not defteri", "A4 sayfada başlayın", PaperStyle.BLANK, WordBlue),
)
private enum class HomeFilterTab(val label: String) {
    ALL("Tümü"),
    NOTES("Notlarım"),
    FILES("Dosyalar"),
}
private sealed interface RecentEntry {
    val id: String
    val title: String
    val subtitle: String
    val timestampMillis: Long
    data class NoteItem(val note: InkNoteSummary, val paperLabel: String) : RecentEntry {
        override val id: String = "note_${note.id}"
        override val title: String = note.title
        override val subtitle: String = "$paperLabel · ${formatDocumentDateTime(note.documentDateMillis)}"
        override val timestampMillis: Long = note.updatedAtMillis
    }
    data class FileItem(val pdf: RecentPdf) : RecentEntry {
        override val id: String = "file_${pdf.uri}"
        override val title: String = pdf.title
        override val subtitle: String = "${pdf.format.label} · ${formatDocumentDateTime(pdf.documentDateMillis)}"
        override val timestampMillis: Long = pdf.openedAtMillis
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnaSayfa(
    recentPdfs: List<RecentPdf>,
    savedNotes: List<InkNoteSummary>,
    onCreateDocument: (HomeTemplate) -> Unit,
    onOpenFile: (Uri, String, DocumentFormat, Long) -> Unit,
    onOpenRecent: (RecentPdf) -> Unit,
    onOpenNote: (InkNoteSummary) -> Unit,
    onRemoveRecent: (RecentPdf) -> Unit,
    onDeleteNote: (InkNoteSummary) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    account: HesapBilgisi?,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedTab by rememberSaveable { mutableStateOf(HomeFilterTab.ALL) }
    var pendingRemoval by remember { mutableStateOf<RecentEntry?>(null) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val isCompact = windowWidth < 600.dp
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val (title, format) = withContext(Dispatchers.IO) {
                    val resolvedTitle = runCatching { context.displayName(uri) }.getOrDefault("Belge")
                    val resolvedFormat = runCatching {
                        DocumentFormat.fromFile(resolvedTitle, context.contentResolver.getType(uri))
                    }.getOrNull()
                    resolvedTitle to resolvedFormat
                }
                if (format != null) onOpenFile(uri, title, format, System.currentTimeMillis())
            }
        }
    }
    pendingRemoval?.let { entry ->
        val isNote = entry is RecentEntry.NoteItem
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(if (isNote) "Notu sil?" else "Son kullanılanlardan kaldır?") },
            text = {
                Text(
                    if (isNote) {
                        "Bu not ve çizimleri uygulamadan kalıcı olarak silinecek."
                    } else {
                        "Dosyanın kendisi silinmez; yalnızca NotebookIA listesinden kaldırılır."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (entry) {
                            is RecentEntry.NoteItem -> onDeleteNote(entry.note)
                            is RecentEntry.FileItem -> onRemoveRecent(entry.pdf)
                        }
                        pendingRemoval = null
                    },
                ) {
                    Text(if (isNote) "Notu sil" else "Listeden kaldır")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) { Text("Vazgeç") }
            },
        )
    }
    val allEntries = remember(savedNotes, recentPdfs) {
        val notes = savedNotes.map { note ->
            val paperLabel = PaperStyle.entries.firstOrNull { it.name == note.paperStyleName }?.label ?: "Not"
            RecentEntry.NoteItem(note, paperLabel)
        }
        val files = recentPdfs.map { RecentEntry.FileItem(it) }
        (notes + files).sortedByDescending { it.timestampMillis }
    }
    val filteredEntries = remember(allEntries, selectedTab, searchQuery) {
        val byTab = when (selectedTab) {
            HomeFilterTab.ALL -> allEntries
            HomeFilterTab.NOTES -> allEntries.filterIsInstance<RecentEntry.NoteItem>()
            HomeFilterTab.FILES -> allEntries.filterIsInstance<RecentEntry.FileItem>()
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            byTab.take(15)
        } else {
            byTab.filter {
                it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
            }.take(15)
        }
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
                drawerContainerColor = Color.White,
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = WordBlueTint,
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = WordBlue,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = account?.ad?.trim()?.firstOrNull()?.uppercase() ?: "N",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = account?.ad?.ifBlank { "NotebookIA" } ?: "Misafir Kullanıcı",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = account?.eposta?.ifBlank { "Notlar bu cihazda saklanır" }
                                        ?: "Notlar bu cihazda saklanır",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Text(
                        "ÇALIŞMA ALANI",
                        modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 4.dp),
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                    DrawerMenuItem("▤", "Notlarım", selectedTab == HomeFilterTab.NOTES) {
                        coroutineScope.launch { drawerState.close() }
                        selectedTab = HomeFilterTab.NOTES
                    }
                    DrawerMenuItem("▣", "PDF Belgelerim", selectedTab == HomeFilterTab.FILES) {
                        coroutineScope.launch { drawerState.close() }
                        selectedTab = HomeFilterTab.FILES
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = BorderSubtle)
                    Text(
                        "HESAP VE UYGULAMA",
                        modifier = Modifier.padding(start = 24.dp, top = 4.dp, bottom = 4.dp),
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                    DrawerMenuItem("✦", "Yapay Zekâ Bağla", false) {
                        coroutineScope.launch { drawerState.close() }
                        onOpenAiSettings()
                    }
                    DrawerMenuItem("◉", "Hesabım", false) {
                        coroutineScope.launch { drawerState.close() }
                        onOpenAccount()
                    }
                    DrawerMenuItem("⚙", "Ayarlar", false) {
                        coroutineScope.launch { drawerState.close() }
                        onOpenSettings()
                    }
                }
            }
        },
    ) {
    Scaffold(containerColor = PageBackground) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) {
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                            if (searchQuery.isNotEmpty()) searchQuery = ""
                            focusManager.clearFocus()
                            true
                        } else false
                    } else {
                        when (event.key) {
                            Key.N -> { onCreateDocument(homeTemplates.first()); true }
                            Key.O -> { openFile.launch(supportedMimeTypes); true }
                            Key.F -> { searchFocusRequester.requestFocus(); true }
                            else -> false
                        }
                    }
                },
        ) {
            // Word tarzı üst gezinme ve arama şeridi
            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 2.dp, end = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.open() } },
                            modifier = Modifier.size(44.dp).semantics { contentDescription = "Menüyü aç" },
                        ) {
                            Text("☰", color = WordBlue, fontSize = 21.sp, fontWeight = FontWeight.Medium)
                        }
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = WordBlue,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "N",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "NotebookIA",
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (!isCompact) {
                                Text(
                                    text = "Belgelerin için sakin bir alan",
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(
                            onClick = { openFile.launch(supportedMimeTypes) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, WordBlue.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = WordBlueTint.copy(alpha = 0.45f),
                                contentColor = WordBlue,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            FolderGlyph(tint = WordBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Dosya aç", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    // Arama kutusu
                    Box(
                        modifier = Modifier
                            .widthIn(max = 1080.dp)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 22.dp),
                    ) {
                        WordSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            focusRequester = searchFocusRequester,
                        )
                    }
                }
            }
            // Ana içerik alanı
            Column(
                modifier = Modifier
                    .widthIn(max = 1080.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 22.dp, vertical = 20.dp)
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // 1. Bölüm: Yeni (Word Şablon Şeridi)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Yeni",
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Yeni not oluşturulduğunda tarih otomatik kaydedilir",
                                color = TextSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(homeTemplates, key = { it.id }) { template ->
                            WordTemplateCard(
                                template = template,
                                modifier = Modifier.width(180.dp),
                            ) {
                                onCreateDocument(template)
                            }
                        }
                    }
                }
                // 2. Bölüm: Son Kullanılanlar (Word Tablo Görünümü)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isCompact) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Son kullanılanlar",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                HomeFilterTab.entries.forEach { tab ->
                                    val count = when (tab) {
                                        HomeFilterTab.ALL -> allEntries.size
                                        HomeFilterTab.NOTES -> savedNotes.size
                                        HomeFilterTab.FILES -> recentPdfs.size
                                    }
                                    WordTabChip(
                                        label = if (count > 0) tab.label + " (" + count + ")" else tab.label,
                                        selected = selectedTab == tab,
                                        onClick = { selectedTab = tab },
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Son kullanılanlar",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HomeFilterTab.entries.forEach { tab ->
                                    val count = when (tab) {
                                        HomeFilterTab.ALL -> allEntries.size
                                        HomeFilterTab.NOTES -> savedNotes.size
                                        HomeFilterTab.FILES -> recentPdfs.size
                                    }
                                    WordTabChip(
                                        label = if (count > 0) tab.label + " (" + count + ")" else tab.label,
                                        selected = selectedTab == tab,
                                        onClick = { selectedTab = tab },
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderSubtle),
                    ) {
                        if (filteredEntries.isEmpty()) {
                            EmptyRecentState(
                                isSearching = searchQuery.isNotBlank(),
                                onClearSearch = { searchQuery = "" },
                                onOpenFile = { openFile.launch(supportedMimeTypes) },
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Tablo sütun başlıkları
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFFAFBFD))
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Ad",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!isCompact) {
                                        Text(
                                            text = "Son açılış",
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(BorderSubtle),
                                )
                                filteredEntries.forEachIndexed { index, entry ->
                                    WordRecentRow(
                                        entry = entry,
                                        showTimestamp = !isCompact,
                                        onClick = {
                                            when (entry) {
                                                is RecentEntry.NoteItem -> onOpenNote(entry.note)
                                                is RecentEntry.FileItem -> onOpenRecent(entry.pdf)
                                            }
                                        },
                                        onRemove = { pendingRemoval = entry },
                                    )
                                    if (index < filteredEntries.lastIndex) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(start = 64.dp)
                                                .height(1.dp)
                                                .background(Color(0xFFF0F2F5)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (isCompact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "PDF dosyaları cihazda kalır. Google hesabıyla girişte yalnızca boş notlar yedeklenir.",
                            color = TextMuted,
                            fontSize = 12.sp,
                        )
                        TextButton(
                            onClick = onOpenPrivacyPolicy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("Gizlilik politikası", fontSize = 12.sp)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "PDF dosyaları cihazda kalır. Google hesabıyla girişte yalnızca boş notlar yedeklenir.",
                            color = TextMuted,
                            fontSize = 12.sp,
                        )
                        TextButton(
                            onClick = onOpenPrivacyPolicy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("Gizlilik politikası", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
    }
}
@Composable
private fun DrawerMenuItem(
    glyph: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = {
            Text(
                label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 14.sp,
            )
        },
        selected = selected,
        onClick = onClick,
        icon = {
            Surface(
                modifier = Modifier.size(30.dp),
                shape = RoundedCornerShape(10.dp),
                color = if (selected) Color.White else WordBlueTint.copy(alpha = 0.65f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        glyph,
                        color = WordBlue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        modifier = Modifier.padding(horizontal = 12.dp),
        shape = RoundedCornerShape(14.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = WordBlueTint,
            unselectedContainerColor = Color.Transparent,
            selectedIconColor = WordBlue,
            unselectedIconColor = TextSecondary,
            selectedTextColor = WordBlue,
            unselectedTextColor = TextPrimary,
        ),
    )
}
@Composable
private fun WordSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        placeholder = { Text("Belgelerde ara", color = TextMuted, fontSize = 14.sp) },
        leadingIcon = { SearchGlyph(tint = TextSecondary, modifier = Modifier.size(19.dp)) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                TextButton(onClick = { onQueryChange("") }) { Text("Temizle", color = WordBlue) }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = WordBlue,
            unfocusedBorderColor = BorderSubtle,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = WordBlue,
        ),
    )
}
@Composable
private fun WordTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Tab, onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) WordBlueTint else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) WordBlue.copy(alpha = 0.35f) else Color.Transparent),
    ) {
        Text(
            text = label,
            color = if (selected) WordBlue else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
        )
    }
}
@Composable
private fun WordTemplateCard(
    template: HomeTemplate,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val isBlank = template.paperStyle == PaperStyle.BLANK
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 112.dp).fillMaxWidth().height(132.dp),
            shape = RoundedCornerShape(8.dp),
            color = Color.White,
            border = BorderStroke(
                width = if (isBlank) 1.5.dp else 1.dp,
                color = if (isBlank) WordBlue.copy(alpha = 0.42f) else BorderSubtle,
            ),
            shadowElevation = 1.dp,
        ) {
            TemplatePreview(style = template.paperStyle, modifier = Modifier.fillMaxSize())
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = template.title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = template.subtitle,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
@Composable
private fun TemplatePreview(
    style: PaperStyle,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.background(style.backgroundColor)) {
        if (style == PaperStyle.BLANK) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(WordBlueTint, radius = 20.dp.toPx(), center = center)
            drawLine(
                color = WordBlue,
                start = Offset(center.x - 8.dp.toPx(), center.y),
                end = Offset(center.x + 8.dp.toPx(), center.y),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = WordBlue,
                start = Offset(center.x, center.y - 8.dp.toPx()),
                end = Offset(center.x, center.y + 8.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            return@Canvas
        }
        val lineColor = style.lineColor.copy(alpha = 0.85f)
        val step = 14.dp.toPx()
        when (style) {
            PaperStyle.DOT -> {
                var x = step
                while (x < size.width) {
                    var y = step
                    while (y < size.height) {
                        drawCircle(lineColor, radius = 1.dp.toPx(), center = Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }
            PaperStyle.GRID, PaperStyle.DARK_GRID -> {
                var x = 0f
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 0.8.dp.toPx())
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 0.8.dp.toPx())
                    y += step
                }
            }
            PaperStyle.LINED -> {
                var y = step
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 0.8.dp.toPx())
                    y += step
                }
            }
            else -> Unit
        }
    }
}
@Composable
private fun WordRecentRow(
    entry: RecentEntry,
    showTimestamp: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    var showActions by remember(entry.id) { mutableStateOf(false) }
    val (badgeBg, badgeFg, badgeText) = when (entry) {
        is RecentEntry.NoteItem -> Triple(WordBlueTint, WordBlue, "NOT")
        is RecentEntry.FileItem -> when (entry.pdf.format) {
            DocumentFormat.PDF -> Triple(Color(0xFFFFEFEA), Color(0xFFB54731), "PDF")
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(8.dp),
            color = badgeBg,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = badgeText,
                    color = badgeFg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = entry.subtitle,
                color = TextMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showTimestamp) {
            Text(
                text = formatOpenedAt(entry.timestampMillis),
                color = TextSecondary,
                fontSize = 12.sp,
            )
        }
        Text(
            text = "›",
            color = TextMuted,
            fontSize = 20.sp,
        )
        Box {
            TextButton(
                onClick = { showActions = true },
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Daha fazla seçenek: ${entry.title}" },
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("⋮", color = TextSecondary, fontSize = 20.sp)
            }
            DropdownMenu(
                expanded = showActions,
                onDismissRequest = { showActions = false },
            ) {
                DropdownMenuItem(
                    text = {
                        Text(if (entry is RecentEntry.NoteItem) "Notu sil" else "Listeden kaldır")
                    },
                    onClick = {
                        showActions = false
                        onRemove()
                    },
                )
            }
        }
    }
}
@Composable
private fun EmptyRecentState(
    isSearching: Boolean,
    onClearSearch: () -> Unit,
    onOpenFile: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (isSearching) "Eşleşen belge bulunamadı" else "Henüz açılmış belge veya not yok",
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (isSearching) {
                "Farklı bir anahtar kelime deneyin veya aramayı temizleyin."
            } else {
                "Yukarıdan yeni bir sayfa oluşturun ya da cihazınızdan bir PDF açın."
            },
            color = TextSecondary,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = if (isSearching) onClearSearch else onOpenFile,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, BorderSubtle),
        ) {
            Text(
                text = if (isSearching) "Aramayı temizle" else "Cihazdan dosya seç",
                color = WordBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
@Composable
private fun SearchGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension * 0.34f
        val center = Offset(size.width * 0.44f, size.height * 0.44f)
        drawCircle(
            color = tint,
            radius = r,
            center = center,
            style = Stroke(width = 1.6.dp.toPx()),
        )
        drawLine(
            color = tint,
            start = Offset(center.x + r * 0.72f, center.y + r * 0.72f),
            end = Offset(size.width * 0.88f, size.height * 0.88f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
@Composable
private fun FolderGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.1f, h * 0.28f)
            lineTo(w * 0.42f, h * 0.28f)
            lineTo(w * 0.52f, h * 0.38f)
            lineTo(w * 0.9f, h * 0.38f)
            lineTo(w * 0.9f, h * 0.82f)
            lineTo(w * 0.1f, h * 0.82f)
            close()
        }
        drawPath(path, color = tint, style = Stroke(width = 1.6.dp.toPx()))
    }
}
private fun formatOpenedAt(time: Long): String =
    SimpleDateFormat("d MMM · HH:mm", Locale.forLanguageTag("tr-TR")).format(Date(time))

private val supportedMimeTypes = arrayOf("application/pdf")
private fun Context.displayName(uri: Uri): String {
    val queriedName = runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                } else {
                    null
                }
            }
    }.getOrNull()
    return queriedName?.takeIf { it.isNotBlank() } ?: "Belge"
}
