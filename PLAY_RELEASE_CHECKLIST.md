# Google Play yayın hazırlığı

## Uygulama kimliği

Play paket kimliği `com.notebookai` olarak ayarlandı. Google Play Console'da ilk uygulama kaydını oluşturmadan önce bu kimliğin kullanılabilir olduğunu doğrulayın; Play'de yayımlandıktan sonra değiştirilemez.

## Upload imzası

Upload anahtarını proje deposunun dışında oluşturun ve aşağıdaki Gradle özelliklerini kullanıcının `~/.gradle/gradle.properties` dosyasına ekleyin. Bu dosyayı, keystore'u veya parolaları Git'e eklemeyin.

```properties
NOTEBOOKIA_RELEASE_STORE_FILE=/absolute/path/to/notebookia-upload.jks
NOTEBOOKIA_RELEASE_STORE_PASSWORD=replace-locally
NOTEBOOKIA_RELEASE_KEY_ALIAS=notebookia-upload
NOTEBOOKIA_RELEASE_KEY_PASSWORD=replace-locally
```

İmzalı Play App Bundle oluşturmak için:

```shell
./gradlew :app:bundleRelease
```

Keystore özellikleri hazır değilse `bundleRelease` bilerek durur. Debug ve yerel release derlemeleri bu denetimden etkilenmez.

## Play Console

- Gizlilik politikasının `PRIVACY_POLICY.md` içeriğini geliştiriciye ait, herkese açık ve kalıcı bir HTTPS adresinde yayınlayın. Aynı metin uygulamanın içinden de açılabilir.
- Play Console'da gizlilik politikası adresini, geliştirici iletişim e-postasını ve güncel Data Safety beyanını girin.
- İçerik derecelendirmesi, reklam beyanı, hedef kitle, mağaza açıklaması, simge, ekran görüntüleri ve gerekli uygulama erişim bilgilerini tamamlayın.
- Uygulama mağaza kaydının destek e-postasını gizlilik politikasındaki iletişim yönlendirmesiyle uyumlu tutun.
- İlk gönderim öncesinde imzalı App Bundle'ı test kanalına yükleyip Play ön incelemesi ve gerçek cihaz testlerini tamamlayın.
- Her güncellemede `versionCode` değerini artırın.

Hedef SDK 37; Google Play'in 31 Ağustos 2026'dan itibaren yeni uygulamalar için istediği API 36 alt sınırının üzerindedir.
