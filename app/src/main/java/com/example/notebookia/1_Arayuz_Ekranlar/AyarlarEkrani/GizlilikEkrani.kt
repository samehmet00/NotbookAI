package com.example.notebookia._1_Arayuz_Ekranlar.AyarlarEkrani
import com.example.notebookia._1_Arayuz_Ekranlar.CizimVeBelgeEkrani.*
import com.example.notebookia._1_Arayuz_Ekranlar.Tema.*
import com.example.notebookia._3_Yapay_Zeka_Sistemi.*
import com.example.notebookia._4_Veri_Ve_Senkronizasyon.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
private val PolicyBackground = Color(0xFFF5F6F8)
private val PolicyInk = Color(0xFF172033)
private val PolicyMuted = Color(0xFF5E6B7A)
private val PolicyBlue = Color(0xFF185ABD)
@Composable
internal fun GizlilikEkrani(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PolicyBackground)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) {
                Text("Geri", color = PolicyBlue)
            }
            Text(
                "Gizlilik",
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                color = PolicyInk,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Gizlilik Politikası",
                style = MaterialTheme.typography.headlineMedium,
                color = PolicyInk,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Son güncelleme: 8 Aralık 2026",
                style = MaterialTheme.typography.bodySmall,
                color = PolicyMuted,
            )
            PolicySection(
                title = "NotebookIA ve verileriniz",
                body = "NotebookIA not ve PDF belgelerinizi cihazda düzenler. Google hesabı ve isteğe bağlı boş not yedeklemesi sunulur; reklam veya analiz kullanılmaz.",
            )
            PolicySection(
                title = "Cihazda saklanan bilgiler",
                body = "Notlar, çizimler, biçim tercihleri ve son açılan dosya kayıtları uygulamanın özel alanında cihazda tutulur. PDF dosyaları ve PDF açıklamaları buluta yüklenmez.",
            )
            PolicySection(
                title = "Dosya erişimi",
                body = "Dosyaları Android sistem seçicisi üzerinden siz seçersiniz. Uygulama yalnızca seçtiğiniz dosyayı açar veya kaydetme sırasında seçtiğiniz hedefe yazar. Seçilen dosya bulut tabanlı bir sağlayıcıdaysa, o sağlayıcının kendi gizlilik koşulları da geçerlidir.",
            )
            PolicySection(
                title = "Yapay zekâ",
                body = "AI sağlayıcı anahtarları Android Keystore ile cihazda şifrelenerek saklanır. Özetleme, OCR, soru-cevap veya üretim eylemi başlatıldığında seçtiğiniz metin ya da sayfa görüntüsü HTTPS ile seçili sağlayıcıya gönderilir. Google uygulama girişi Gemini API yetkisi yerine geçmez.",
            )
            PolicySection(
                title = "Verilerin silinmesi",
                body = "Not silindiğinde çevrimiçiyseniz bulut kopyası da silinir. Oturumu kapatmak bulut notlarını kaldırmaz. Uygulamayı kaldırmak cihazdaki notları siler, hesaptaki yedekleri silmez. Dışa aktardığınız dosyalar seçtiğiniz konumda kalır.",
            )
            PolicySection(
                title = "İzinler ve ağ",
                body = "Uygulama genel depolama erişimi istemez; dosyaları Android sistem seçicisiyle açar. İnternet Google oturumu, isteğe bağlı boş not eşitlemesi ve sizin başlattığınız AI istekleri için kullanılır.",
            )
            PolicySection(
                title = "Politika değişiklikleri ve iletişim",
                body = "Önemli değişikliklerde bu metin güncellenir. Sorularınız için Google Play'deki NotebookIA geliştirici iletişim adresini kullanabilirsiniz.",
            )
        }
    }
}
@Composable
private fun PolicySection(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = PolicyInk,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = PolicyMuted,
            )
        }
    }
}
