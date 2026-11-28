package com.example.notebookia.ui.ink

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notebookia.data.document.DocumentFormat
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class HomeTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val paperStyle: PaperStyle,
    val accent: Color,
)

internal val homeTemplates = listOf(
    HomeTemplate("blank", "Boş sayfa", "Temiz bir tuval", PaperStyle.BLANK, Color(0xFF1677A8)),
    HomeTemplate("dots", "Noktalı notlar", "Serbest not ve çizimler", PaperStyle.DOT, Color(0xFF4B7A62)),
    HomeTemplate("grid", "Kareli plan", "Düzenli notlar ve şemalar", PaperStyle.GRID, Color(0xFF735DC8)),
    HomeTemplate("lined", "Çizgili defter", "Yazı yazmak için", PaperStyle.LINED, Color(0xFFE28A3B)),
    HomeTemplate("dark", "Koyu tuval", "Gece çalışmaları için", PaperStyle.DARK_GRID, Color(0xFF64748B)),
)

internal data class RecentPdf(
    val uri: String,
    val title: String,
    val openedAtMillis: Long,
    val format: DocumentFormat = DocumentFormat.PDF,
)

@Composable
internal fun HomeScreen(
    recentPdfs: List<RecentPdf>,
    onCreateDocument: (HomeTemplate) -> Unit,
    onCreateEditable: (DocumentFormat, Boolean) -> Unit,
    onOpenFile: (Uri, String, DocumentFormat, Boolean) -> Unit,
    onOpenRecent: (RecentPdf) -> Unit,
) {
    val context = LocalContext.current
    val openFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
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

    Scaffold(containerColor = Color(0xFFF4F6F8)) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1120.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 24.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF174B70),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("N", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        }
                    }
                    Text(
                        "NOTEBOOK IA",
                        color = Color(0xFF31536B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.4.sp,
                    )
                    Spacer(Modifier.weight(1f))
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    "Belgelerin için\nsade bir çalışma alanı.",
                    color = Color(0xFF142F43),
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Word ve Excel dosyalarını aç, düzenle ve dışa aktar.",
                    color = Color(0xFF647789),
                    fontSize = 15.sp,
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF174B70), Color(0xFF287DA0)),
                            ),
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Çalışma alanın",
                            color = Color(0xFFCBE7F5),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Bir PDF aç veya\nşablon seç.",
                            color = Color.White,
                            fontSize = 22.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { openFile.launch(supportedMimeTypes) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF174B70),
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Dosya aç", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        modifier = Modifier.size(84.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White.copy(alpha = 0.12f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("DOC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text("Yeni belge", color = Color(0xFF142F43), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onCreateEditable(DocumentFormat.WORD, false) }) { Text("Word") }
                    OutlinedButton(onClick = { onCreateEditable(DocumentFormat.SPREADSHEET, false) }) { Text("Excel") }
                    OutlinedButton(onClick = { onCreateEditable(DocumentFormat.WORD, true) }) { Text("Form") }
                }

                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Text(
                            "Şablondan başla",
                            color = Color(0xFF142F43),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Boş sayfa ve hazır çalışma düzenleri",
                            color = Color(0xFF718394),
                            fontSize = 13.sp,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text("5 şablon", color = Color(0xFF718394), fontSize = 12.sp)
                }
                Spacer(Modifier.height(14.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(homeTemplates, key = { it.id }) { template ->
                        TemplateCard(template = template) { onCreateDocument(template) }
                    }
                }

                Spacer(Modifier.height(30.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            "Son dosyalar",
                            color = Color(0xFF142F43),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Son kullandığın dosyalara buradan dön",
                            color = Color(0xFF718394),
                            fontSize = 13.sp,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (recentPdfs.isNotEmpty()) {
                        Text(
                            "${recentPdfs.size} dosya",
                            color = Color(0xFF718394),
                            fontSize = 12.sp,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))

                if (recentPdfs.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 17.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(46.dp),
                                shape = RoundedCornerShape(15.dp),
                                color = Color(0xFFEAF2F7),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("DOC", color = Color(0xFF174B70), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Henüz açılan dosya yok",
                                    color = Color(0xFF203A4D),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "Bir belge seçtiğinde burada görünür.",
                                    color = Color(0xFF718394),
                                    fontSize = 13.sp,
                                )
                            }
                            OutlinedButton(
                                onClick = { openFile.launch(supportedMimeTypes) },
                                shape = RoundedCornerShape(13.dp),
                            ) {
                                Text("Dosya seç")
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recentPdfs.take(8).forEach { pdf ->
                            RecentPdfCard(pdf = pdf) { onOpenRecent(pdf) }
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    "Dosyalarınız seçildikleri yerde kalır.",
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = Color(0xFF8494A2),
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: HomeTemplate,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(156.dp)
            .height(170.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(9.dp)) {
            TemplatePreview(
                style = template.paperStyle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                template.title,
                color = Color(0xFF203A4D),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                template.subtitle,
                color = Color(0xFF82909D),
                fontSize = 11.sp,
                maxLines = 1,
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
            drawCircle(Color(0xFFE7EDF1), radius = 18.dp.toPx(), center = center)
            drawLine(
                color = Color(0xFF6D8799),
                start = Offset(center.x - 7.dp.toPx(), center.y),
                end = Offset(center.x + 7.dp.toPx(), center.y),
                strokeWidth = 2.dp.toPx(),
            )
            drawLine(
                color = Color(0xFF6D8799),
                start = Offset(center.x, center.y - 7.dp.toPx()),
                end = Offset(center.x, center.y + 7.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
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
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(size.width * 0.56f, size.height * 0.64f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.23f, size.height * 0.2f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
        )
        drawLine(
            color = templateAccent(style).copy(alpha = 0.8f),
            start = Offset(size.width * 0.61f, size.height * 0.71f),
            end = Offset(size.width * 0.74f, size.height * 0.71f),
            strokeWidth = 2.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        drawCircle(
            color = templateAccent(style),
            radius = 4.dp.toPx(),
            center = Offset(size.width * 0.76f, size.height * 0.29f),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
private fun RecentPdfCard(
    pdf: RecentPdf,
    onClick: () -> Unit,
) {
    val badgeColor = when (pdf.format) {
        DocumentFormat.PDF -> Color(0xFFFFEFEA)
        DocumentFormat.WORD -> Color(0xFFE8EFFB)
        DocumentFormat.SPREADSHEET, DocumentFormat.CSV -> Color(0xFFE6F3EA)
        DocumentFormat.TEXT -> Color(0xFFF0EEF8)
    }
    val badgeTextColor = when (pdf.format) {
        DocumentFormat.PDF -> Color(0xFFB54731)
        DocumentFormat.WORD -> Color(0xFF315DA8)
        DocumentFormat.SPREADSHEET, DocumentFormat.CSV -> Color(0xFF32804F)
        DocumentFormat.TEXT -> Color(0xFF6B5A9C)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(15.dp),
                color = badgeColor,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(pdf.format.label, color = badgeTextColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    pdf.title,
                    color = Color(0xFF203A4D),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    pdf.format.label + " · " + formatOpenedAt(pdf.openedAtMillis),
                    color = Color(0xFF82909D),
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
            Text("›", color = Color(0xFF82909D), fontSize = 26.sp)
        }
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

private fun templateAccent(style: PaperStyle): Color = when (style) {
    PaperStyle.DOT -> Color(0xFF4B7A62)
    PaperStyle.GRID -> Color(0xFF735DC8)
    PaperStyle.LINED -> Color(0xFFE28A3B)
    PaperStyle.DARK_GRID -> Color(0xFF94A3B8)
    PaperStyle.BLANK -> Color(0xFF1677A8)
}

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
