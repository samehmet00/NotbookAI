# NotebookIA Gizlilik Politikası

**Son güncelleme: 8 Aralık 2026**

NotebookIA not ve PDF belgelerini cihazınızda düzenler. Hesap ve yapay zekâ özellikleri isteğe bağlıdır.

## Cihazda saklanan bilgiler

Notlar, çizimler, düzen tercihleri ve son açılan dosya kayıtları uygulamanın özel alanında tutulur. PDF dosyaları uygulama tarafından buluta yüklenmez. Bir PDF'e eklenen çizimler de PDF ile ilişkili yerel belge verisi olarak tutulur.

## Google hesabı ve not yedekleme

Google ile giriş isteğe bağlıdır. Giriş yapıldığında yalnızca uygulama içindeki boş notlar, kullanıcının kendi Firebase hesabına bağlı Firestore alanında eşitlenir. PDF dosyaları, PDF açıklamaları ve seçilen dosyaların URI'leri bu yedeklemeye dahil edilmez. Oturumu kapatmak bulut yedeklerini silmez; notu uygulamadan silmek için internet bağlantısı gerekir ve işlem bulut silmesi tamamlanınca yerel kopyayı kaldırır. Uygulamayı kaldırmak cihazdaki notları siler, ancak hesaptaki yedekleri kaldırmaz.

## Dosya erişimi

Dosyaları Android sistem seçicisi üzerinden siz seçersiniz. Uygulama yalnızca seçtiğiniz dosyayı açar veya kaydetme sırasında seçtiğiniz hedefe yazar. Seçilen dosya başka bir bulut sağlayıcısındaysa o sağlayıcının gizlilik koşulları da geçerlidir.

## Yapay zekâ

Yapay zekâ özellikleri için sağlayıcı API anahtarını siz eklersiniz. Anahtar Android Keystore kullanılarak cihazda şifrelenmiş biçimde saklanır ve buluta eşitlenmez. Özetleme, OCR, soru-cevap veya üretim eylemini başlattığınızda, seçtiğiniz metin ya da sayfa görüntüsü seçili AI sağlayıcısına HTTPS üzerinden gönderilir. Sağlayıcının veri işleme ve saklama kuralları da geçerlidir.

Google ile uygulamaya giriş, Gemini API erişim anahtarı yerine geçmez. Gemini API hesabı için ayrı API kimlik doğrulaması gerekir.

## İzinler ve ağ

Uygulama genel depolama erişimi istemez; Android seçici aracılığıyla seçtiğiniz dosyalara erişir. İnternet bağlantısı Google oturumu, isteğe bağlı not eşitlemesi ve siz başlattığınızda AI sağlayıcısı istekleri için kullanılır.

## Politika değişiklikleri ve iletişim

Önemli değişikliklerde bu metin güncellenir. Sorularınız için Google Play'deki NotebookIA geliştirici iletişim adresini kullanabilirsiniz.
