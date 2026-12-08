# 3. Yapay Zekâ Sistemi

Bu bölüm sağlayıcı modellerini, API bağlantısını, belge analizini ve yanıt doğrulamasını içerir. Şema önerileri önce güvenli JSON olarak doğrulanır, ardından düzenlenebilir çizim nesnelerine çevrilir.

- `YapayZekaBaglayici.kt`: sağlayıcı API'lerine istek gönderir.
- `BelgeAnalizAsistani.kt`: belge metnini ve sayfa bilgisini istek bağlamına ekler.
- `TuvalCizimAsistani.kt`: AI şema yanıtını sınırlar ve çizim komutlarına dönüştürür.
