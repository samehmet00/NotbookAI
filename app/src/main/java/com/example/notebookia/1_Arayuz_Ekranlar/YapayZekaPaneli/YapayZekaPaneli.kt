package com.example.notebookia._1_Arayuz_Ekranlar.YapayZekaPaneli
import com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani.*
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
import com.example.notebookia._3_Yapay_Zeka_Sistemi.*
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.UUID
private val AiBlue = Color(0xFF185ABD)
private val AiBlueTint = Color(0xFFEBF2FC)
private val AiBorder = Color(0xFFE1E5EC)
private val AiInk = Color(0xFF172033)
private val AiMuted = Color(0xFF64748B)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun YapayZekaPaneli(
    config: AiProviderConfig,
    isDocumentMode: Boolean,
    isPdfMode: Boolean,
    currentPageNumber: Int,
    pageCount: Int,
    documentTextProvider: () -> String,
    capturePageImage: suspend () -> ByteArray?,
    onOpenConnections: () -> Unit,
    onInsertIntoBlankDoc: (String) -> Unit,
    onReplaceBlankDocText: (String) -> Unit,
    onInsertTableIntoBlankDoc: (WordDocumentObject.Table) -> Unit,
    onAddFloatingNoteBox: (String) -> Unit,
    onApplySuggestedTitle: (String) -> Unit,
    onApplyDiagram: (List<AiCanvasCommand>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val messages = remember { mutableStateListOf<AiChatMessage>() }
    val listState = rememberLazyListState()
    var includePageImage by remember(isPdfMode, config.supportsVision) {
        mutableStateOf(config.supportsVision)
    }
    var includeDocumentText by remember(isDocumentMode) { mutableStateOf(true) }
    var promptInput by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }
    fun dispatchPrompt(
        displayPrompt: String,
        actualPrompt: String,
        forceVision: Boolean? = null,
        forceText: Boolean? = null,
    ) {
        if (isSending) return
        if (!config.isConfigured) {
            onOpenConnections()
            return
        }
        val useVision = (forceVision ?: includePageImage) && config.supportsVision
        val useText = forceText ?: includeDocumentText
        val requestPrompt = BelgeAnalizAsistani.preparePrompt(actualPrompt)
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = displayPrompt,
            includedImage = useVision,
        )
        messages += userMsg
        isSending = true
        feedbackBanner = null
        scope.launch {
            val imageBytes = if (useVision) runCatching { capturePageImage() }.getOrNull() else null
            val docText = if (useText) {
                BelgeAnalizAsistani.documentContext(
                    text = documentTextProvider(),
                    pageNumber = currentPageNumber,
                    pageCount = pageCount,
                )
            } else {
                null
            }
            val result = YapayZekaBaglayici.sendMessage(
                config = config,
                history = messages.dropLast(1),
                userPrompt = requestPrompt,
                documentTextContext = docText,
                imagePngBytes = imageBytes,
            )
            isSending = false
            result.onSuccess { reply ->
                messages += AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = reply,
                    includedImage = imageBytes != null,
                )
            }.onFailure { err ->
                messages += AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = err.message ?: "Yapay zekâ isteği başarısız oldu.",
                    isError = true,
                )
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        modifier = Modifier.fillMaxHeight(0.92f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .imePadding(),
        ) {
            // Üst başlık ve bağlantı durumu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AiBlueTint,
                ) {
                    Box(Modifier.padding(8.dp)) {
                        NotebookIcon(NotebookGlyph.AI, tint = AiBlue, size = 20.dp)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NotebookIA Asistan",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AiInk,
                    )
                    Text(
                        text = if (config.isConfigured) {
                            "${config.provider.shortName} · ${config.modelId}"
                        } else {
                            "AI sağlayıcısı bağlı değil"
                        },
                        fontSize = 12.sp,
                        color = if (config.isConfigured) Color(0xFF18794E) else Color(0xFFB42318),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onOpenConnections,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (config.isConfigured) "Sağlayıcı" else "Anahtar ekle",
                        fontSize = 12.sp,
                        color = AiBlue,
                    )
                }
                if (messages.isNotEmpty()) {
                    TextButton(
                        onClick = { messages.clear() },
                        contentPadding = PaddingValues(horizontal = 6.dp),
                    ) {
                        Text("Temizle", fontSize = 12.sp, color = AiMuted)
                    }
                }
            }
            if (!config.isConfigured) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = AiBlueTint.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, AiBlue.copy(alpha = 0.25f)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "AI sağlayıcınızı bağlayın",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AiInk,
                        )
                        Text(
                            text = "Gemini, OpenAI, Claude veya OpenAI uyumlu sağlayıcınızın API anahtarını ekleyerek PDF analizini, el yazısı OCR'ı, özetlemeyi ve akıllı yazımı kullanabilirsiniz. Anahtar cihazda şifreli saklanır.",
                            fontSize = 13.sp,
                            color = AiMuted,
                        )
                        Button(
                            onClick = onOpenConnections,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AiBlue),
                        ) {
                            Text("Sağlayıcı anahtarı ekle")
                        }
                    }
                }
                return@Column
            }
            // Bağlam seçenekleri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (config.supportsVision) {
                    FilterChip(
                        selected = includePageImage,
                        onClick = { includePageImage = !includePageImage },
                        label = {
                            Text(
                                "Sayfa Görüntüsü ($currentPageNumber/$pageCount)",
                                fontSize = 12.sp,
                            )
                        },
                    )
                }
                FilterChip(
                    selected = includeDocumentText,
                    onClick = { includeDocumentText = !includeDocumentText },
                    label = { Text("Belge Metni", fontSize = 12.sp) },
                )
            }
            // Hızlı AI Eylemleri şeridi
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AiActionType.entries.forEach { action ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isSending) {
                                val docText = documentTextProvider()
                                val shouldSendImage = action.prefersVision && config.supportsVision &&
                                    (isPdfMode || includePageImage || docText.isBlank())
                                val shouldSendText = docText.isNotBlank()
                                dispatchPrompt(
                                    displayPrompt = action.label,
                                    actualPrompt = action.promptInstruction,
                                    forceVision = shouldSendImage,
                                    forceText = shouldSendText,
                                )
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF6F8FB),
                        border = BorderStroke(1.dp, AiBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = action.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AiInk,
                            )
                        }
                    }
                }
            }
            feedbackBanner?.let { banner ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFEAF7EF),
                ) {
                    Text(
                        text = banner,
                        color = Color(0xFF18794E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            HorizontalDivider(color = AiBorder, modifier = Modifier.padding(top = 6.dp))
            // Sohbet geçmişi
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFFFAFBFD)),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isPdfMode) {
                                    "PDF Sayfası $currentPageNumber/$pageCount üzerinde çalışmaya hazır"
                                } else {
                                    "Belge ve çizimleriniz üzerinde çalışmaya hazır"
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AiInk,
                            )
                            Text(
                                text = "Yukarıdaki hızlı araçlardan birini seçin veya aşağıya kendi sorunuzu yazın.",
                                fontSize = 12.sp,
                                color = AiMuted,
                            )
                        }
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    val parsedTable = remember(msg.id, msg.text) {
                        if (!msg.isUser && !msg.isError) YapayZekaBaglayici.parseMarkdownTable(msg.text) else null
                    }
                    val parsedDiagram = remember(msg.id, msg.text) {
                        if (!msg.isUser && !msg.isError) TuvalCizimAsistani.parse(msg.text) else null
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                msg.isError -> Color(0xFFFEF3F2)
                                msg.isUser -> AiBlue
                                else -> Color.White
                            },
                            border = if (msg.isUser) null else BorderStroke(
                                1.dp,
                                if (msg.isError) Color(0xFFFECDCA) else AiBorder,
                            ),
                            modifier = Modifier.fillMaxWidth(0.92f),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = msg.text,
                                    color = when {
                                        msg.isError -> Color(0xFFB42318)
                                        msg.isUser -> Color.White
                                        else -> AiInk
                                    },
                                    fontSize = 13.5.sp,
                                )
                                if (!msg.isUser && !msg.isError) {
                                    if (parsedDiagram != null) {
                                        Text(
                                            text = "Önizleme · ${parsedDiagram.size} şekil",
                                            color = AiMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        CanvasDiagramPreview(
                                            commands = parsedDiagram,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(112.dp)
                                                .background(Color(0xFFF8FAFC), RoundedCornerShape(10.dp))
                                                .padding(8.dp),
                                        )
                                    }
                                    HorizontalDivider(color = AiBorder)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        ActionMiniChip("Kopyala") {
                                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                                            clipboard?.setPrimaryClip(ClipData.newPlainText("AI Yanıtı", msg.text))
                                            feedbackBanner = "Yanıt panoya kopyalandı"
                                        }
                                        if (isDocumentMode) {
                                            ActionMiniChip("Belgeye Ekle") {
                                                onInsertIntoBlankDoc(msg.text)
                                                feedbackBanner = "Yanıt belgeye eklendi"
                                            }
                                            ActionMiniChip("Metni Değiştir") {
                                                onReplaceBlankDocText(msg.text)
                                                feedbackBanner = "Sayfa metni güncellendi"
                                            }
                                            if (parsedTable != null) {
                                                ActionMiniChip("Tablo Olarak Ekle") {
                                                    onInsertTableIntoBlankDoc(parsedTable)
                                                    feedbackBanner = "Tablo belgeye eklendi"
                                                }
                                            }
                                        }
                                        if (parsedDiagram != null) {
                                            ActionMiniChip("Çizime Uygula") {
                                                onApplyDiagram(parsedDiagram)
                                                feedbackBanner = "Şema sayfaya eklendi; geri alınabilir"
                                            }
                                        }
                                        ActionMiniChip(
                                            if (isPdfMode) "PDF'e Not Kutusu Ekle" else "Yüzen Not Kutusu Ekle",
                                        ) {
                                            onAddFloatingNoteBox(msg.text)
                                            feedbackBanner = "Metin kutusu sayfaya eklendi"
                                        }
                                        if (msg.text.length in 2..80 && !msg.text.contains('\n')) {
                                            ActionMiniChip("Başlık Yap") {
                                                onApplySuggestedTitle(msg.text.trim().trim('"', '«', '»'))
                                                feedbackBanner = "Belge başlığı güncellendi"
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (isSending) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(4.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Yanıt oluşturuluyor…", fontSize = 12.sp, color = AiMuted)
                        }
                    }
                }
            }
            HorizontalDivider(color = AiBorder)
            // Alt giriş çubuğu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    modifier = Modifier.weight(1f),
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    placeholder = {
                        Text(
                            if (isPdfMode) "PDF hakkında sor veya komut ver…" else "Belge hakkında sor veya yazdır…",
                            fontSize = 13.sp,
                        )
                    },
                )
                Button(
                    onClick = {
                        val trimmed = promptInput.trim()
                        if (trimmed.isNotEmpty()) {
                            promptInput = ""
                            dispatchPrompt(trimmed, trimmed)
                        }
                    },
                    enabled = !isSending && promptInput.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AiBlue),
                    modifier = Modifier.height(50.dp),
                ) {
                    Text("Gönder", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
@Composable
private fun CanvasDiagramPreview(
    commands: List<AiCanvasCommand>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        commands.forEach { command ->
            val start = Offset(command.x1 * size.width, command.y1 * size.height)
            val end = Offset(command.x2 * size.width, command.y2 * size.height)
            val left = minOf(start.x, end.x)
            val top = minOf(start.y, end.y)
            val right = maxOf(start.x, end.x)
            val bottom = maxOf(start.y, end.y)
            val stroke = (command.strokeWidth * density).coerceAtLeast(1f)
            when (command.type) {
                AiCanvasCommand.Type.LINE -> drawLine(command.color, start, end, stroke)
                AiCanvasCommand.Type.ARROW -> {
                    drawLine(command.color, start, end, stroke)
                    val head = 8f * density
                    val angle = kotlin.math.atan2(end.y - start.y, end.x - start.x)
                    val arrow = Path().apply {
                        moveTo(end.x, end.y)
                        lineTo(end.x - head * kotlin.math.cos(angle - 0.45f), end.y - head * kotlin.math.sin(angle - 0.45f))
                        lineTo(end.x - head * kotlin.math.cos(angle + 0.45f), end.y - head * kotlin.math.sin(angle + 0.45f))
                        close()
                    }
                    drawPath(arrow, command.color)
                }
                AiCanvasCommand.Type.RECTANGLE -> drawRect(
                    command.color,
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                    style = Stroke(stroke),
                )
                AiCanvasCommand.Type.ELLIPSE -> drawOval(
                    command.color,
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                    style = Stroke(stroke),
                )
                AiCanvasCommand.Type.TRIANGLE -> {
                    val triangle = Path().apply {
                        moveTo((left + right) / 2f, top)
                        lineTo(right, bottom)
                        lineTo(left, bottom)
                        close()
                    }
                    drawPath(triangle, command.color, style = Stroke(stroke))
                }
                AiCanvasCommand.Type.TEXT -> {
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = command.color.toArgb()
                        textSize = (bottom - top).coerceIn(12f * density, 24f * density)
                    }
                    drawContext.canvas.nativeCanvas.drawText(command.text, left, bottom.coerceAtLeast(top + paint.textSize), paint)
                }
            }
        }
    }
}

@Composable
private fun ActionMiniChip(
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = AiBlueTint.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, AiBlue.copy(alpha = 0.22f)),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = AiBlue,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        )
    }
}
