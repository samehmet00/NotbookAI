package com.example.notebookia.ui.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.sp
import com.example.notebookia.data.ai.AiCredentialStore
import com.example.notebookia.data.ai.AiProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val DarkSurface  = Color(0xFF1A1A2E)
private val DarkSurface2 = Color(0xFF16213E)
private val AccentBlue   = Color(0xFF0066A8)
private val AccentGold   = Color(0xFFFBBC04)

@Composable
internal fun AiConnectionsScreen(onBack: () -> Unit) {
    val context         = LocalContext.current
    val credentialStore = remember(context) { AiCredentialStore(context.applicationContext) }
    val coroutineScope  = rememberCoroutineScope()
    val statusBarPad    = WindowInsets.statusBars.asPaddingValues()

    var selectedProvider by remember { mutableStateOf(AiProvider.GEMINI) }
    var apiKey           by remember { mutableStateOf("") }
    var isConfigured     by remember { mutableStateOf(false) }
    var isLoading        by remember { mutableStateOf(true) }
    var isSaving         by remember { mutableStateOf(false) }
    var statusMessage    by remember { mutableStateOf<String?>(null) }
    var isError          by remember { mutableStateOf(false) }

    LaunchedEffect(selectedProvider) {
        apiKey        = ""
        statusMessage = null
        isError       = false
        isLoading     = true
        try {
            isConfigured = credentialStore.hasCredential(selectedProvider)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            isConfigured  = false
            statusMessage = "Kayıtlı anahtar okunamadı."
            isError       = true
        } finally {
            isLoading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkSurface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarPad.calculateTopPadding())
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // ── Top bar ───────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = onBack,
                    colors  = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = 0.7f)),
                ) {
                    Text("← Tuvale dön")
                }
                Text("✨", fontSize = 24.sp)
            }

            // ── Header ────────────────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text  = "Yapay Zekâ Bağlantıları",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text  = "Kendi API anahtarını ekle (BYOK). Anahtarlar Android Keystore ile şifreli saklanır.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.65f),
                )
            }

            // ── Provider Card ─────────────────────────────────────────────────
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = DarkSurface2,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        "Dış AI Sağlayıcısı",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = provider == selectedProvider,
                                onClick  = {
                                    if (!isSaving) {
                                        selectedProvider = provider
                                        isError = false
                                    }
                                },
                                label   = { Text(provider.displayName) },
                                enabled = !isSaving,
                                colors  = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentBlue,
                                    selectedLabelColor     = Color.White,
                                    containerColor         = Color.White.copy(alpha = 0.08f),
                                    labelColor             = Color.White.copy(alpha = 0.65f),
                                ),
                            )
                        }
                    }

                    OutlinedTextField(
                        value           = apiKey,
                        onValueChange   = { apiKey = it },
                        modifier        = Modifier.fillMaxWidth(),
                        label           = { Text("${selectedProvider.displayName} API Anahtarı") },
                        placeholder     = { Text("Anahtarı buraya yapıştır") },
                        singleLine      = true,
                        enabled         = !isLoading && !isSaving,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType       = KeyboardType.Password,
                            autoCorrectEnabled = false,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor   = AccentBlue,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedLabelColor    = AccentBlue,
                            unfocusedLabelColor  = Color.White.copy(alpha = 0.5f),
                            focusedTextColor     = Color.White,
                            unfocusedTextColor   = Color.White.copy(alpha = 0.85f),
                            cursorColor          = AccentBlue,
                        ),
                    )

                    when {
                        isLoading    -> Text(
                            "Güvenli kayıt kontrol ediliyor…",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.5f),
                        )
                        isConfigured -> Text(
                            "✓ Bu sağlayıcı için cihazda şifreli anahtar mevcut.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AccentGold,
                        )
                    }

                    Button(
                        onClick = {
                            isError       = false
                            statusMessage = null
                            coroutineScope.launch {
                                isSaving = true
                                try {
                                    credentialStore.saveCredential(selectedProvider, apiKey)
                                    apiKey        = ""
                                    isConfigured  = true
                                    statusMessage = "✓ Anahtar bu cihazda şifreli kaydedildi."
                                } catch (e: Exception) {
                                    if (e is CancellationException) throw e
                                    statusMessage = "⚠ Anahtar kaydedilemedi. Girdiyi kontrol et."
                                    isError       = true
                                } finally {
                                    isSaving = false
                                }
                            }
                        },
                        enabled  = !isLoading && !isSaving && apiKey.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors   = ButtonDefaults.buttonColors(
                            containerColor = AccentBlue,
                            contentColor   = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(if (isSaving) "Kaydediliyor…" else "Anahtarı Güvenli Kaydet")
                    }

                    if (isConfigured) {
                        OutlinedButton(
                            onClick = {
                                isError       = false
                                statusMessage = null
                                coroutineScope.launch {
                                    isSaving = true
                                    try {
                                        credentialStore.removeCredential(selectedProvider)
                                        isConfigured  = false
                                        apiKey        = ""
                                        statusMessage = "Anahtar cihazdan silindi."
                                    } catch (e: Exception) {
                                        if (e is CancellationException) throw e
                                        statusMessage = "⚠ Kayıt silinemedi."
                                        isError       = true
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            enabled  = !isSaving,
                            modifier = Modifier.fillMaxWidth(),
                            colors   = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFFF6B6B),
                            ),
                            shape = RoundedCornerShape(12.dp),
                        )  {
                            Text("Kayıtlı Anahtarı Sil")
                        }
                    }
                }
            }

            // ── Status Message ─────────────────────────────────────────────
            statusMessage?.let { message ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isError)
                        Color(0xFFFF6B6B).copy(alpha = 0.15f)
                    else AccentGold.copy(alpha = 0.12f),
                ) {
                    Text(
                        text     = message,
                        modifier = Modifier.padding(14.dp),
                        style    = MaterialTheme.typography.bodyMedium,
                        color    = if (isError) Color(0xFFFF6B6B) else AccentGold,
                    )
                }
            }

            // ── Info Card ─────────────────────────────────────────────────
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = DarkSurface2,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "🔒  Gizlilik & Güvenlik",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Anahtarlar Android Keystore AES-256-GCM ile şifrelenir ve cihaz yedeklerine dahil edilmez.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                    Text(
                        "🤖  Yerel LiteRT modeli ve Ollama bağlantısı sonraki aşamalarda eklenecek.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentGold.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}
