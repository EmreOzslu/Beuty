# Beuty

Kişisel, yayınlanmayacak bir Android uygulaması: ikili karşılaştırmalarla bireysel
estetik tercihleri öğrenir ve okunabilir bir kriter profili çıkarır.

## Nasıl çalışır

1. **Görseller:** Kütüphane sekmesinden kendi klasörün (SAF; alt klasör adı `portrait` /
   `full_body` / `explicit` ise kategori atanır) ya da tek tuşla CelebA-HQ'dan 500'lük paketler.
2. **Analiz:** CLIP ViT-B/32 (ONNX, quantized, ~150 MB, ilk kullanımda Hugging Face'ten iner)
   her görseli cihaz üzerinde 512 boyutlu vektöre çevirir. Veri setindeki erkek yüzleri
   CLIP ile otomatik ayıklanır.
3. **Tercih modeli:** Bayesçi Bradley-Terry (diagonal kovaryans, online Laplace güncellemesi).
   Model diske yazılmaz; açılışta kayıtlı seçimlerden yeniden kurulur.
4. **Çift seçimi:** Aktif öğrenme (beklenen bilgi kazancı en yüksek çift), %10 keşif,
   %8 tutarlılık testi (eski bir kararın tekrarı). Çiftler hep aynı kategoriden.
5. **Profil:** En yüksek skorlu görseller, tutarlılık oranı ve kriterler. Kriter skoru: kütüphanedeki
   görsellerin bir kavrama ("koyu saç", "çil"...) CLIP benzerliği ile tercih skorun arasındaki korelasyon.

Simülasyonda (etkin boyutu ~28 olan sentetik embedding'ler, gürültülü kullanıcı) model gizli
tercihle 50 seçimde ~0.73, 200 seçimde ~0.80, 400 seçimde ~0.91 korelasyon yakalıyor.

## Derleme

Android Studio ile açın veya `./gradlew assembleDebug` (Android SDK gerekir).
Unit testler: `./gradlew test`.

Görseller ve seçimler yalnızca telefonda tutulur; repoya hiçbir veri girmez.
