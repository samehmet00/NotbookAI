# NotebookIA kaynak yapısı

`MainActivity.kt` ve `NotebookApp.kt` uygulamanın açılışını ve gezinmesini yönetir. Uygulama kodunun geri kalanı dört bölüme ayrılmıştır:

1. `1_Arayuz_Ekranlar` — ana sayfa ve sol menü, düzenleyici, AI paneli, hesap ve ayarlar.
2. `2_Cizim_Ve_PDF_Motoru` — belge modelleri, koordinat dönüşümü, sayfa kırpma, metin kutusu, çoklu sayfa ve PDF işlemleri.
3. `3_Yapay_Zeka_Sistemi` — sağlayıcı bağlantıları, belge analizi ve çizim yanıtı doğrulama.
4. `4_Veri_Ve_Senkronizasyon` — Room notları, PDF önbelleği, Google oturumu, sadece boş notlar için Firestore eşitlemesi ve şifreli AI anahtarları.

Klasör adları istenen sade sırayı korur. Kotlin paket adları aynı sıralamayı `_1_`, `_2_`, `_3_` ve `_4_` ile yazar; böylece paket segmentleri Kotlin tanımlayıcı kurallarına uyar.

## Firebase kurulumu

Uygulama Firebase olmadan hesapsız kullanılabilir. Google girişi ve not yedeklemesi için Firebase Console'da `com.notebookai` Android uygulamasını ekleyin, Authentication'da Google sağlayıcısını açın, debug ve yayın sertifikalarının SHA-1 parmak izlerini kaydedin ve güncel `google-services.json` dosyasını `app/` içine yerleştirin. Firestore veritabanını oluşturup kökteki `firestore.rules` kurallarını yayımlayın. Uygulamanın Gradle yapılandırması google-services eklentisini yalnızca config dosyası bulunduğunda uygular.

Firestore yolu `users/{uid}/notes/{noteId}` olur. Not gövdesi 180.000 karakterlik parçalara ayrılır ve bu parçalar yalnızca not sahibi tarafından okunabilir. PDF dosyaları, PDF açıklamaları ve dosya URI'leri bu eşitleme biçimine alınmaz.

## AI sağlayıcı bağlantısı

Google uygulama oturumu Gemini Developer API için OAuth yetkisi sağlamaz. Gemini API anahtarla doğrulanır; sağlayıcı anahtarı Android Keystore ile cihazda şifreli saklanır. Uygulamaya girişten ayrı olarak AI ayarlarında sağlayıcı anahtarını eklemek gerekir.
