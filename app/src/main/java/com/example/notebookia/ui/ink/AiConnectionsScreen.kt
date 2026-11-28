package com.example.notebookia.ui.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.notebookia.data.ai.AiCredentialStore
import com.example.notebookia.data.ai.AiProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val PageBg = Color(0xFFF6F8FB)
private val CardBg = Color(0xFFFFFFFF)
private val CardBorder = Color(0xFFE2E8F0)
private val InkPrimary = Color(0xFF0F172A)
private val InkMuted = Color(0xFF64748B)
private val AccentBlue = Color(0xFF155EEF)

@Composable
internal fun AiConnectionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val credentialStore = remember(context) { AiCredentialStore(context.applicationContext) }
    val coroutineScope = rememberCoroutineScope()

    var selectedProvider by remember { mutableStateOf(AiProvider.GEMINI) }
    var apiKey by remember { mutableStateOf("") }
    var isConfigured by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(selectedProvider) {
        apiKey = ""
        statusMessage = null
        isError = false
        isLoading = true
        try {
            isConfigured = credentialStore.hasCredential(selectedProvider)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            isConfigured = false
            statusMessage = "Kayıtlı anahtar okunamadı."
            isError = true
        } finally {
            isLoading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = onBack,
                    colors = ButtonDefaults.textButtonColors(contentColor = AccentBlue),
                ) {
                    Text("Tuvale dön", fontWeight = FontWeight.Medium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NotebookIcon(NotebookGlyph.AI, tint = AccentBlue, size = 20.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "BYOK",
                        style = MaterialTheme.typography.labelLarge,
                        color = AccentBlue,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Yapay Zekâ Bağlantıları",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Kendi API anahtarını ekle. Anahtarlar Android Keystore AES-256-GCM ile cihazda şifrelenir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBg,
                shadowElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        "Dış AI Sağlayıcısı",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = provider == selectedProvider,
                                onClick = {
                                    if (!isSaving) {
                                        selectedProvider = provider
                                        isError = false
                                    }
                                },
                                label = { Text(provider.displayName) },
                                enabled = !isSaving,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFEBF2FE),
                                    selectedLabelColor = AccentBlue,
                                    containerColor = PageBg,
                                    labelColor = InkMuted,
                                ),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("${selectedProvider.displayName} API Anahtarı") },
                        placeholder = { Text("Anahtarı buraya yapıştır") },
                        singleLine = true,
                        enabled = !isLoading && !isSaving,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = CardBorder,
                            focusedLabelColor = AccentBlue,
                            unfocusedLabelColor = InkMuted,
                            focusedTextColor = InkPrimary,
                            unfocusedTextColor = InkPrimary,
                            cursorColor = AccentBlue,
                        ),
                    )

                    when {
                        isLoading -> Text(
                            "Güvenli kayıt kontrol ediliyor…",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                        )

                        isConfigured -> Text(
                            "Bu sağlayıcı için cihazda şifreli bir anahtar kayıtlı.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF079455),
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    Button(
                        onClick = {
                            isError = false
                            statusMessage = null
                            coroutineScope.launch {
                                isSaving = true
                                try {
                                    credentialStore.saveCredential(selectedProvider, apiKey)
                                    apiKey = ""
                                    isConfigured = true
                                    statusMessage = "Anahtar bu cihazda şifreli olarak kaydedildi."
                                } catch (e: Exception) {
                                    if (e is CancellationException) throw e
                                    statusMessage = "Anahtar kaydedilemedi. Girdiyi kontrol et."
                                    isError = true
                                } finally {
                                    isSaving = false
                                }
                            }
                        },
                        enabled = !isLoading && !isSaving && apiKey.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentBlue,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(if (isSaving) "Kaydediliyor…" else "Anahtarı Güvenli Kaydet")
                    }

                    if (isConfigured) {
                        OutlinedButton(
                            onClick = {
                                isError = false
                                statusMessage = null
                                coroutineScope.launch {
                                    isSaving = true
                                    try {
                                        credentialStore.removeCredential(selectedProvider)
                                        isConfigured = false
                                        apiKey = ""
                                        statusMessage = "Anahtar cihazdan silindi."
                                    } catch (e: Exception) {
                                        if (e is CancellationException) throw e
                                        statusMessage = "Kayıt silinemedi."
                                        isError = true
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFD92D20),
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Kayıtlı Anahtarı Sil")
                        }
                    }
                }
            }

            statusMessage?.let { message ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isError) Color(0xFFFEF3F2) else Color(0xFFECFDF3),
                ) {
                    Text(
                        text = message,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) Color(0xFFB42318) else Color(0xFF067647),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBg,
                shadowElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NotebookIcon(NotebookGlyph.LOCK_ON, tint = InkPrimary, size = 18.dp)
                        Text(
                            "Gizlilik ve Yerel Yapay Zekâ",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        "Anahtarlar cihaz yedeklerine alınmayan özel alanda tutulur. Dış AI istekleri yalnızca senin tetiklediğin sayfa veya seçimlerle çalışacak şekilde tasarlanmıştır.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                    )
                    Text(
                        "Yerel LiteRT şekil tanıma ve Gemma/Qwen özetleme motoru sonraki adımlarda çevrimdışı olarak entegre edilecektir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentBlue,
                    )
                }
            }
        }
    }
}
