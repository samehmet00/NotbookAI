package com.example.notebookia._1_Arayuz_Ekranlar.HesapVeAyarlarEkrani

/** Google girişini ve isteğe bağlı boş not yedeklemesini tek ekranda yönetir. */
import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.BelgeVeritabani
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.GoogleHesapYoneticisi
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.HesapBilgisi
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.NotBulutSenkronizasyonu
import kotlinx.coroutines.launch

@Composable
internal fun HesapEkrani(
    noteStore: BelgeVeritabani,
    onBack: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onNotesChanged: () -> Unit,
    onAccountChanged: (HesapBilgisi?) -> Unit,
) {
    val context = LocalContext.current
    val manager = remember(context) { GoogleHesapYoneticisi(context.applicationContext) }
    val cloud = remember { NotBulutSenkronizasyonu(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var account by remember(manager) { mutableStateOf(manager.aktifHesap()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            TextButton(onClick = onBack) { Text("‹ Geri") }
            Text("Hesabım", style = MaterialTheme.typography.headlineSmall)
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (account == null) {
                        Text("İsteğe bağlı giriş", style = MaterialTheme.typography.titleMedium)
                        Text("Giriş yapmadan notları bu cihazda kullanabilirsiniz. Google hesabıyla giriş açılırsa sadece boş notlar buluta yedeklenir; PDF dosyaları cihazda kalır.")
                        Button(
                            onClick = {
                                val activity = context as? Activity
                                if (activity == null) {
                                    status = "Google girişi bir Android etkinliğinden başlatılmalı."
                                } else {
                                    scope.launch {
                                        busy = true
                                        status = null
                                        runCatching {
                                            account = manager.googleIleGiris(activity).also(onAccountChanged)
                                            cloud.tumNotlariEslestir(noteStore)
                                            onNotesChanged()
                                        }.onFailure { status = it.message ?: "Google girişi başarısız." }
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy,
                        ) {
                            if (busy) CircularProgressIndicator()
                            else Text("Google ile giriş yap ve notları eşitle")
                        }
                    } else {
                        Text("${account?.ad?.ifBlank { "Google hesabı" } ?: "Google hesabı"} ile giriş yapıldı", style = MaterialTheme.typography.titleMedium)
                        Text(account?.eposta.orEmpty())
                        Text("Boş notlar Firestore'da bu kullanıcı hesabına özel alanda tutulur. PDF ve PDF açıklamaları yüklenmez.")
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    status = null
                                    runCatching {
                                        cloud.tumNotlariEslestir(noteStore)
                                        onNotesChanged()
                                    }.onSuccess { status = "Not eşitlemesi tamamlandı." }
                                        .onFailure { status = it.message ?: "Notlar eşitlenemedi." }
                                    busy = false
                                }
                            },
                            enabled = !busy,
                        ) { Text("Notları şimdi eşitle") }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    runCatching { manager.cikis() }
                                        .onSuccess {
                                            account = null
                                            onAccountChanged(null)
                                            status = "Oturum kapatıldı."
                                        }
                                        .onFailure { status = it.message ?: "Oturum kapatılamadı." }
                                    busy = false
                                }
                            },
                            enabled = !busy,
                        ) { Text("Oturumu kapat") }
                    }
                }
            }
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Yapay zekâ", style = MaterialTheme.typography.titleMedium)
                    Text("Google hesabıyla uygulamaya giriş, Gemini API erişimi vermez. Gemini API anahtar kullanır; anahtar cihazda şifreli tutulur. Buradan sağlayıcı bağlantılarını yönetin.")
                    OutlinedButton(onClick = onOpenAiSettings) { Text("Yapay zekâ sağlayıcılarını aç") }
                }
            }
            status?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(4.dp))
        }
    }
}
