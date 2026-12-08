# 2. Çizim ve PDF Motoru

Bu bölüm sayfa ve çizim modellerini, kalem koordinat dönüşümünü, sayfa sınırlandırmayı, metin kutusu taşıma/boyutlandırmasını, çoklu sayfayı, şekil tanımayı ve PDF dışa aktarmayı içerir. Ekran kodu çizim verisini bu ortak motor üzerinden işler.

- `KalemVeKoordinat.kt`: dokunma koordinatlarını zoom ve sayfa konumuna göre dönüştürür.
- `SayfaSinirlayici.kt`: canlı kalem ve çizim katmanına aynı sayfa kırpma sınırını verir.
- `MetinKutusuYoneticisi.kt`: metin kutusunu sayfada tutar, taşır ve iki eksende boyutlandırır.
- `CokluSayfaYoneticisi.kt`: sayfa ekleme, gezinme ve PDF sayfalarına bölmeyi yönetir.
- `PdfKaydedici.kt`: PDF'leri açar, anotasyonları işler ve notları PDF olarak dışa aktarır.

### PDF kaleminin bırakınca sola kayma nedeni ve düzeltmesi

Canlı çizim kırpılmış sayfa kutusunda başlar; kalıcı çizim tam tuvalin sayfa başlangıcına göre çizilir. Bu iki katman farklı yerel başlangıç noktaları kullandığında, kalem bırakılırken geçici çizgi kalıcı çizgiyle aynı konuma düşmez. Ortak denklem `world = (pointerLocal - (pageScreenOrigin - clipScreenOrigin)) / zoom` olur. `KalemVeKoordinat.pointerToWorldMatrix` bu ters dönüşümü açık matris değerleriyle kurar; kalıcı çizim de aynı `effectiveOffsetX/Y` ve `canvasScale` ile `screen = world * zoom + pageScreenOrigin` uygular. PDF sayfa kenarı bu iki katmanda da `SayfaSinirlayici` ile kırpılır.
