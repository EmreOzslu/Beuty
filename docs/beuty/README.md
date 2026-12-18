# Beuty · Zevk Defteri
[**Tek dosyalık Beuty.html’i indir**](https://raw.githubusercontent.com/EmreOzslu/Beuty/refs/heads/ccr-6ec79e17-pmx6b5/docs/beuty/Beuty.html) ve bir tarayıcıda aç. Kaynakların ayrı durduğu sürüm `index.html`; Android uygulaması ayrı ve değiştirilmedi.

1. **Kütüphane → Fotoğraf ekle.** Kendi seçtiğin izinli yetişkin görsellerini kullan. İlk turda 100–150 farklı kare iyi bir başlangıç. Aynı kişiye aynı etiketi ver; ışık, çekim, stil, ifade gibi notları virgülle ayır. Portre ve tam boy ayrı öğrenilir.
2. **Puanla.** İlk 12 puanlanan grup kalibrasyon. Sonra her 10 kartın dokuzu yüksek tahmin, biri keşif. Küçük havuzda kalan kartlar kullanılabilir; yeni kişiler önceliklidir.
3. **Karşılaştır.** Yakın puanlı farklı kişilerin, veya aynı kişinin iki karesinin farkını işaretle. Farklı kişilerin seçimleri yalnız yakın sıralamaları etkiler; 10 puan sayısını değiştirmez.
4. **Profil.** İlk kez görülen, kişi etiketli ve modelin gerçek örneği olan kartlar isabet hesabına girer. Tam 10 ve en az 9 ayrı; keşif başarısı üçüncü sayaç. İlk 12 grup ve önceden puanlanan kişiler bu ölçüme girmez. Örüntüler birer ilişki, sebep ya da nesnel standart değildir.
5. **Yedek.** Varsayılan profil, fotoğraf ve puanlar IndexedDB’de yerel kalır. GitHub’a gönderilmez. Yedek dosyası fotoğraf içerir; özel tut. Açık kaynak sayfa/indirilen HTML aynı depoyu paylaşmayabilir. Tarayıcı verilerini temizlemek defteri silebilir.

Model, kullanıcının verdiği etiketler ve puanlar ile çalışır; Android’deki CLIP modeli web sürümünde yok. Tam dosya kopyaları SHA-256 ile ayıklanır; aynı kişinin farklı fotoğraflarını kişi etiketi birleştirir. Otomatik kimlik, yaş tahmini, Instagram/kişisel fotoğraf tarama, paketlenmiş fotoğraf koleksiyonu ve hesap yok. 90/10 bir gösterim dağılımıdır, 10 puan isabet garantisi değildir.

`node docs/beuty/test.cjs` model kontrolü; `node docs/beuty/build-standalone.cjs` tek dosyayı yeniden üretir.
