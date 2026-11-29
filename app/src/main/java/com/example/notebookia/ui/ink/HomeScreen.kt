package com.example.notebookia.ui.ink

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notebookia.data.document.DocumentFormat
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
    HomeTemplate("blank", "Boş belge", "Temiz sayfa", PaperStyle.BLANK, WordBlue),
    HomeTemplate("lined", "Çizgili defter", "Not ve metinler", PaperStyle.LINED, Color(0xFFE28A3B)),
    HomeTemplate("grid", "Kareli plan", "Şema ve tablolar", PaperStyle.GRID, Color(0xFF735DC8)),
    HomeTemplate("dots", "Noktalı sayfa", "Serbest çizim", PaperStyle.DOT, Color(0xFF4B7A62)),
    HomeTemplate("dark", "Koyu tuval", "Gece modu", PaperStyle.DARK_GRID, Color(0xFF64748B)),
)

internal data class RecentPdf(
    val uri: String,
    val title: String,
    val openedAtMillis: Long,
    val format: DocumentFormat = DocumentFormat.PDF,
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
        override val id: String = "note_${note.hashCode()}_${note.updatedAtMillis}"
        override val title: String = note.title
        override val subtitle: String = paperLabel
        override val timestampMillis: Long = note.updatedAtMillis
    }

    data class FileItem(val pdf: RecentPdf) : RecentEntry {
        override val id: String = "file_${pdf.uri}"
        override val title: String = pdf.title
        override val subtitle: String = pdf.format.label
        override val timestampMillis: Long = pdf.openedAtMillis
    }
}

@Composable
internal fun HomeScreen(
    recentPdfs: List<RecentPdf>,
    savedNotes: List<InkNoteSummary>,
    onCreateDocument: (HomeTemplate) -> Unit,
    onOpenFile: (Uri, String, DocumentFormat, Boolean) -> Unit,
    onOpenRecent: (RecentPdf) -> Unit,
    onOpenNote: (InkNoteSummary) -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(HomeFilterTab.ALL) }

    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val title = context.displayName(uri)
            val format = runCatching {
                DocumentFormat.fromFile(title, context.contentResolver.getType(uri))
            }.getOrNull()
            if (format != null) {
                val canReopen = runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }.isSuccess
                onOpenFile(uri, title, format, canReopen)
            }
        }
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

    Scaffold(containerColor = PageBackground) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Word tarzı üst gezinme ve arama şeridi
            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1080.dp)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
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
                        Text(
                            text = "NotebookIA",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        )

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
                    .padding(horizontal = 22.dp, vertical = 20.dp),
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
                                text = "Boş sayfayla başlayın veya hazır düzen seçin",
                                color = TextSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(homeTemplates, key = { it.id }) { template ->
                            WordTemplateCard(template = template) {
                                onCreateDocument(template)
                            }
                        }
                    }
                }

                // 2. Bölüm: Son Kullanılanlar (Word Tablo Görünümü)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                        // Word filtre sekmeleri
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HomeFilterTab.entries.forEach { tab ->
                                val count = when (tab) {
                                    HomeFilterTab.ALL -> allEntries.size
                                    HomeFilterTab.NOTES -> savedNotes.size
                                    HomeFilterTab.FILES -> recentPdfs.size
                                }
                                WordTabChip(
                                    label = if (count > 0) "${tab.label} ($count)" else tab.label,
                                    selected = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                )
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
                                    Text(
                                        text = "Son açılış",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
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
                                        onClick = {
                                            when (entry) {
                                                is RecentEntry.NoteItem -> onOpenNote(entry.note)
                                                is RecentEntry.FileItem -> onOpenRecent(entry.pdf)
                                            }
                                        },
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

                Text(
                    text = "Belgeler cihazınızda saklanır; dosya erişimi yalnızca seçtiğiniz içerikler için verilir.",
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun WordSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFF3F5F8),
        border = BorderStroke(1.dp, if (query.isNotEmpty()) WordBlue.copy(alpha = 0.5f) else BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SearchGlyph(tint = TextSecondary, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Notlarda ve son belgelerde ara...",
                        color = TextMuted,
                        fontSize = 13.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 13.sp,
                    ),
                    cursorBrush = SolidColor(WordBlue),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Text(
                    text = "Temizle",
                    color = WordBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { onQueryChange("") },
                )
            }
        }
    }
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun WordTemplateCard(
    template: HomeTemplate,
    onClick: () -> Unit,
) {
    val isBlank = template.paperStyle == PaperStyle.BLANK
    Column(
        modifier = Modifier
            .width(128.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // Word tarzı A4 dikey belge önizleme sayfası
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(
                width = if (isBlank) 1.5.dp else 1.dp,
                color = if (isBlank) WordBlue.copy(alpha = 0.45f) else BorderSubtle,
            ),
            shadowElevation = 1.dp,
        ) {
            TemplatePreview(
                style = template.paperStyle,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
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
    onClick: () -> Unit,
) {
    val (badgeBg, badgeFg, badgeText) = when (entry) {
        is RecentEntry.NoteItem -> Triple(WordBlueTint, WordBlue, "NOT")
        is RecentEntry.FileItem -> when (entry.pdf.format) {
            DocumentFormat.PDF -> Triple(Color(0xFFFFEFEA), Color(0xFFB54731), "PDF")
            DocumentFormat.WORD -> Triple(WordBlueTint, WordBlue, "DOCX")
            DocumentFormat.SPREADSHEET, DocumentFormat.CSV -> Triple(Color(0xFFE6F3EA), Color(0xFF287246), entry.pdf.format.label)
            DocumentFormat.TEXT -> Triple(Color(0xFFF0EEF8), Color(0xFF5D4D8C), "TXT")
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

        Text(
            text = formatOpenedAt(entry.timestampMillis),
            color = TextSecondary,
            fontSize = 12.sp,
        )

        Text(
            text = "›",
            color = TextMuted,
            fontSize = 20.sp,
        )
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
                "Yukarıdan yeni bir sayfa oluşturun ya da cihazınızdan PDF, DOCX veya tablo açın."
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

private val supportedMimeTypes = arrayOf(
    "application/pdf",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "text/plain",
    "text/csv",
)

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
    return queriedName?.takeIf { it.isNotBlank() } ?: "PDF belgesi"
}