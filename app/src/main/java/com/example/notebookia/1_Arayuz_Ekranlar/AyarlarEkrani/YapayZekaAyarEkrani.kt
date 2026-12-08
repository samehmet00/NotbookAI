package com.example.notebookia._1_Arayuz_Ekranlar.AyarlarEkrani
import com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.Tema.*
import com.example.notebookia._3_Yapay_Zeka_Sistemi.*
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
private val PageBackground = Color(0xFFF5F6F8)
private val AccentBlue = Color(0xFF185ABD)
private val AccentBlueTint = Color(0xFFEBF2FC)
private val InkPrimary = Color(0xFF172033)
private val InkMuted = Color(0xFF64748B)
private val BorderSubtle = Color(0xFFE1E5EC)
@Composable
internal fun YapayZekaAyarEkrani(
    onBack: () -> Unit,
    onConfigUpdated: ((AiProviderConfig) -> Unit)? = null,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { GuvenliAnahtarKasasi(context.applicationContext) }
    var selectedProvider by remember { mutableStateOf(AiProviderType.GEMINI) }
    var apiKey by remember { mutableStateOf("") }
    var modelId by remember { mutableStateOf(AiProviderType.GEMINI.recommendedModels.first()) }
    var customBaseUrl by remember { mutableStateOf(AiProviderType.OPENAI_COMPATIBLE.defaultBaseUrl) }
    var customVision by remember { mutableStateOf(true) }
    var lastVerifiedAt by remember { mutableStateOf<Long?>(null) }
    var configuredSet by remember { mutableStateOf(emptySet<AiProviderType>()) }
    var showKeyPlaintext by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    suspend fun loadProvider(provider: AiProviderType) {
        val loaded = store.loadProviderConfig(provider)
        selectedProvider = provider
        apiKey = loaded.apiKey
        modelId = loaded.modelId
        customBaseUrl = loaded.customBaseUrl
        customVision = loaded.customSupportsVision
        lastVerifiedAt = loaded.lastVerifiedAtMillis
        configuredSet = store.configuredProviders()
        statusMessage = null
    }
    LaunchedEffect(store) {
        val active = store.loadActiveConfig()
        selectedProvider = active.provider
        apiKey = active.apiKey
        modelId = active.modelId
        customBaseUrl = active.customBaseUrl
        customVision = active.customSupportsVision
        lastVerifiedAt = active.lastVerifiedAtMillis
        configuredSet = store.configuredProviders()
    }
    fun currentDraftConfig(): AiProviderConfig = AiProviderConfig(
        provider = selectedProvider,
        apiKey = apiKey.trim(),
        modelId = modelId.trim().ifBlank { selectedProvider.recommendedModels.first() },
        customBaseUrl = customBaseUrl.trim().ifBlank { selectedProvider.defaultBaseUrl },
        customSupportsVision = customVision,
        lastVerifiedAtMillis = lastVerifiedAt,
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onBack) {
                Text("‹ Geri", color = AccentBlue, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = "Yapay Zekâ Bağlantıları",
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(64.dp))
        }
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Yerel AI + BYOK bilgi kartı
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AccentBlueTint,
                    ) {
                        Box(Modifier.padding(12.dp)) {
                            NotebookIcon(NotebookGlyph.AI, tint = AccentBlue, size = 24.dp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "AI sağlayıcını bağla",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Gemini, OpenAI, Claude veya OpenAI uyumlu bir sağlayıcı için API anahtarını ekleyerek özetleme, el yazısı OCR, yazım düzeltme ve soru-cevap özelliklerini kullanın. Anahtar Android Keystore ile bu cihazda AES-256-GCM kullanılarak şifrelenir. Google uygulama girişi tek başına Gemini API erişimi vermez.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                        )
                    }
                }
            }
            // Sağlayıcı seçimi
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "1. Yapay Zekâ Sağlayıcısı Seçin",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    AiProviderType.entries.forEach { provider ->
                        val isSelected = provider == selectedProvider
                        val hasKey = provider in configuredSet
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    scope.launch { loadProvider(provider) }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) AccentBlueTint.copy(alpha = 0.6f) else Color(0xFFFAFBFD),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) AccentBlue else BorderSubtle,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = provider.displayName,
                                        color = if (isSelected) AccentBlue else InkPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                    )
                                    Text(
                                        text = provider.subtitle,
                                        color = InkMuted,
                                        fontSize = 12.sp,
                                    )
                                }
                                if (hasKey) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFFEAF7EF),
                                    ) {
                                        Text(
                                            text = "Bağlı",
                                            color = Color(0xFF18794E),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // Bağlantı bilgileri formu
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BorderSubtle),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "2. ${selectedProvider.shortName} Kimlik & Model Ayarları",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(
                            onClick = { runCatching { uriHandler.openUri(selectedProvider.keyHelpUrl) } },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text("API Anahtarı Al ↗", color = AccentBlue, fontSize = 12.sp)
                        }
                    }
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = {
                            apiKey = it
                            statusMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("${selectedProvider.shortName} API Anahtarı") },
                        placeholder = { Text("Anahtarınızı yapıştırın…") },
                        visualTransformation = if (showKeyPlaintext) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            TextButton(onClick = { showKeyPlaintext = !showKeyPlaintext }) {
                                Text(if (showKeyPlaintext) "Gizle" else "Göster", fontSize = 12.sp)
                            }
                        },
                    )
                    if (selectedProvider == AiProviderType.OPENAI_COMPATIBLE) {
                        Text(
                            text = "Hazır Sağlayıcı Adresleri",
                            fontSize = 12.sp,
                            color = InkMuted,
                            fontWeight = FontWeight.Medium,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            compatibleEndpointPresets.forEach { preset ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            customBaseUrl = preset.baseUrl
                                            modelId = preset.defaultModel
                                            statusMessage = null
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (customBaseUrl == preset.baseUrl) AccentBlueTint else Color(0xFFF6F8FB),
                                    border = BorderStroke(1.dp, BorderSubtle),
                                ) {
                                    Text(
                                        text = preset.label,
                                        fontSize = 12.sp,
                                        color = InkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = customBaseUrl,
                            onValueChange = { customBaseUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Sunucu Adresi (HTTPS)") },
                            placeholder = { Text("https://openrouter.ai/api/v1") },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Görsel / PDF Analizi (Vision)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "Seçili model sayfa görüntüsü ve el yazısı okumayı destekliyorsa açık tutun",
                                    fontSize = 11.sp,
                                    color = InkMuted,
                                )
                            }
                            Switch(
                                checked = customVision,
                                onCheckedChange = { customVision = it },
                            )
                        }
                    }
                    Text(
                        text = "Önerilen Modeller",
                        fontSize = 12.sp,
                        color = InkMuted,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        selectedProvider.recommendedModels.forEach { rec ->
                            val active = modelId == rec
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { modelId = rec },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) AccentBlueTint else Color(0xFFF6F8FB),
                                border = BorderStroke(1.dp, if (active) AccentBlue else BorderSubtle),
                            ) {
                                Text(
                                    text = rec,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) AccentBlue else InkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = modelId,
                        onValueChange = { modelId = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Model Kimliği") },
                    )
                    statusMessage?.let { (ok, msg) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (ok) Color(0xFFEAF7EF) else Color(0xFFFEF3F2),
                            border = BorderStroke(
                                1.dp,
                                if (ok) Color(0xFFA6F4C5) else Color(0xFFFECDCA),
                            ),
                        ) {
                            Text(
                                text = msg,
                                color = if (ok) Color(0xFF067647) else Color(0xFFB42318),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val draft = currentDraftConfig()
                                isTesting = true
                                statusMessage = null
                                scope.launch {
                                    val result = YapayZekaBaglayici.testConnection(draft)
                                    isTesting = false
                                    result.onSuccess { reply ->
                                        lastVerifiedAt = System.currentTimeMillis()
                                        val verified = draft.copy(lastVerifiedAtMillis = lastVerifiedAt)
                                        store.saveConfig(verified)
                                        configuredSet = store.configuredProviders()
                                        onConfigUpdated?.invoke(verified)
                                        statusMessage = true to "Bağlantı doğrulandı ve kaydedildi ($reply)"
                                    }.onFailure { err ->
                                        statusMessage = false to (err.message ?: "Bağlantı başarısız")
                                    }
                                }
                            },
                            enabled = !isTesting && !isSaving && apiKey.isNotBlank(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (isTesting) "Test ediliyor…" else "Bağlantıyı Test Et")
                        }
                        Button(
                            onClick = {
                                val draft = currentDraftConfig()
                                isSaving = true
                                scope.launch {
                                    runCatching {
                                        YapayZekaBaglayici.validateConfig(draft)
                                        store.saveConfig(draft)
                                    }.onSuccess {
                                        configuredSet = store.configuredProviders()
                                        onConfigUpdated?.invoke(draft)
                                        statusMessage = true to "${selectedProvider.displayName} aktif AI olarak kaydedildi."
                                    }.onFailure { err ->
                                        statusMessage = false to (err.message ?: "Kaydedilemedi")
                                    }
                                    isSaving = false
                                }
                            },
                            enabled = !isTesting && !isSaving && apiKey.isNotBlank(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        ) {
                            Text("Kaydet ve Kullan")
                        }
                    }
                    if (selectedProvider in configuredSet) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    store.clearProvider(selectedProvider)
                                    apiKey = ""
                                    lastVerifiedAt = null
                                    configuredSet = store.configuredProviders()
                                    val nextActive = store.loadActiveConfig()
                                    onConfigUpdated?.invoke(nextActive)
                                    statusMessage = true to "${selectedProvider.shortName} anahtarı cihazdan silindi."
                                }
                            },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Bu sağlayıcının anahtarını kaldır", color = Color(0xFFB42318), fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
