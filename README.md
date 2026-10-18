# Beuty

Kişisel, yayınlanmayacak bir Android uygulaması: ikili karşılaştırmalarla bireysel
estetik tercihleri öğrenir ve okunabilir bir kriter profili çıkarır.

## Durum: iskelet

Çalışan kısımlar:
- Klasör içe aktarma (SAF; alt klasör adı `portrait` / `full_body` / `explicit` ise kategori atanır)
- Dikey ikili seçim ekranı (üst / alt, "eşit", "ikisi de değil"), seçimler Room'a kaydedilir
- Aynı kategori içinden rastgele çift seçimi
- Kütüphane (kategori değiştirme, görsel çıkarma) ve profil ekranı

Arayüzü hazır, uygulaması bekleyen kısımlar (`app/src/main/java/com/beuty/app/ml/`):
- `Embedder`: cihaz üzerinde CLIP/SigLIP (ONNX Runtime)
- `PreferenceModel`: embedding farkı üzerinde Bradley-Terry, online güncelleme
- `PairSelector`: active learning + tutarlılık için tekrar çiftleri
- `ConceptProfiler`: tercih vektörünün metin kavramlarına izdüşümü
- `FaceGenerator`: sentetik yüz üretimi ve tercih yönünde yönlendirme

Stub'lar `AppContainer` içinde gerçek uygulamalarla değiştirilir.

## Derleme

Android Studio ile açın veya `./gradlew assembleDebug` (Android SDK gerekir, `local.properties` içinde `sdk.dir`).
