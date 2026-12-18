# Beuty

**[Beuty Zevk Defteri: 90/10 puanlama ve keşif](./docs/beuty/README.md)** · [Tek dosyalık HTML](https://raw.githubusercontent.com/EmreOzslu/Beuty/refs/heads/ccr-6ec79e17-pmx6b5/docs/beuty/Beuty.html)

Tarayıcı sürümü; 1–10 puanlama, kişi etiketi, ayrı portre/tam boy profili, karşılaştırma, anlaşılır isabet ölçümü ve yerel yedek. Aşağıda mevcut Android uygulaması anlatılıyor.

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
5. **Analiz:** ~900 örüntülük bankadan (saç, göz, yüz yapısı, ten, makyaj, ifade, tarz, vücut,
   fotoğraf ve kombinasyonları; `scripts/generate_concepts.py`) en çok çeken 400 ve iten 400 örüntü,
   her seçimden sonra yeniden hesaplanır. Skor: görsellerin örüntüye CLIP benzerliği ile tercih skoru
   arasındaki korelasyonun posterior beklentisi; ± belirsizlik ve "emin" işareti posterior örneklerinden.
   Ayrıca k-means ile kendiliğinden çıkan arketipler (otomatik adlandırılmış yüz grupları).
6. **Ayıklama:** CLIP zero-shot filtreleri (`assets/filters.json`): erkek, reşit olmayan görünümlü
   (bilerek hassas), fotoğraf olmayan, yüzsüz, grup, düşük kalite; ayrıca kopyalar. 350 ms altındaki
   seçimler muhtemel yanlış tıklama sayılıp 0.25 ağırlıkla modele girer.

Simülasyonda (etkin boyutu ~28 olan sentetik embedding'ler, gürültülü kullanıcı) model gizli
tercihle 50 seçimde ~0.73, 200 seçimde ~0.80, 400 seçimde ~0.91 korelasyon yakalıyor. Aynı
simülasyonda "emin" işaretli örüntü sayısı 15 seçimde 0, 50'de ~66, 100'de ~228, 400'de ~400;
işaretlerin hepsi gerçek tercihle aynı yönde.

CI (`scripts/build_assets.py`) CLIP görüntü modelini ve örüntü/filtre metin vektörlerini APK'ya
gömer; filtreleri 300 gerçek CelebA-HQ görselinde çalıştırıp istatistiklerini log'a basar.

## Derleme

Android Studio ile açın veya `./gradlew assembleDebug` (Android SDK gerekir).
Unit testler: `./gradlew test`.

Görseller ve seçimler yalnızca telefonda tutulur; repoya hiçbir veri girmez.
