"""Örüntü bankasını (app/src/main/assets/concepts.json) üretir.

Tekil özellikler + anlamlı kombinasyonlar. Prompt'lar İngilizce (CLIP), etiketler Türkçe.
Kullanım: python3 scripts/generate_concepts.py
"""
import json
from itertools import product
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "app/src/main/assets/concepts.json"

# (Türkçe etiket, İngilizce ifade)
HAIR_COLOR = [
    ("Siyah", "black"), ("Koyu kahve", "dark brown"), ("Açık kahve", "light brown"),
    ("Kestane", "chestnut"), ("Sarı", "blonde"), ("Platin sarı", "platinum blonde"),
    ("Bal sarısı", "honey blonde"), ("Kızıl", "red"), ("Bakır", "copper"),
    ("Kül rengi", "ash blonde"), ("Gümüş/gri", "silver gray"), ("Pembe boyalı", "pink dyed"),
]
HAIR_LENGTH = [
    ("çok kısa", "very short"), ("kısa", "short"), ("omuz hizası", "shoulder-length"),
    ("uzun", "long"), ("çok uzun", "very long"), ("bob kesim", "bob cut"),
]
HAIR_TEXTURE = [("düz", "straight"), ("dalgalı", "wavy"), ("kıvırcık", "curly"), ("sıkı kıvırcık", "tightly coiled")]
HAIR_STYLE = [
    ("Pixie kesim", "a pixie cut"), ("Kâküllü", "bangs"), ("Perde kâkül", "curtain bangs"),
    ("At kuyruğu", "a ponytail"), ("Dağınık topuz", "a messy bun"), ("Örgülü saç", "braids"),
    ("Toplu saç", "an elegant updo"), ("Yandan ayrılmış saç", "a side part"),
    ("Geriye taranmış saç", "slicked back hair"), ("Hacimli saç", "voluminous hair"),
    ("Parlak düz saç", "sleek shiny hair"), ("Dağınık saç", "messy tousled hair"),
    ("Islak görünümlü saç", "wet look hair"), ("Rüzgârda saç", "windswept hair"),
    ("Yüzü çerçeveleyen katlı saç", "face-framing layers"),
]
EYE_COLOR = [
    ("Kahverengi göz", "brown eyes"), ("Koyu göz", "dark eyes"), ("Ela göz", "hazel eyes"),
    ("Yeşil göz", "green eyes"), ("Mavi göz", "blue eyes"), ("Gri göz", "gray eyes"),
    ("Açık renkli göz", "light colored eyes"),
]
EYE_SHAPE = [
    ("Badem göz", "almond-shaped eyes"), ("Yuvarlak göz", "round eyes"),
    ("Düşük göz kapağı", "hooded eyes"), ("Çekik uçlu göz", "upturned cat eyes"),
    ("Aşağı eğimli göz", "downturned eyes"), ("Tek göz kapağı", "monolid eyes"),
    ("Derin göz", "deep-set eyes"), ("Aralıklı göz", "wide-set eyes"),
    ("İri ceylan gözler", "big doe eyes"), ("Uzun kirpikler", "long eyelashes"),
    ("Keskin bakışlı gözler", "sharp piercing eyes"), ("Yorgun gözler", "tired eyes"),
]
BROWS = [
    ("Kalın kaş", "thick eyebrows"), ("İnce kaş", "thin eyebrows"), ("Kemerli kaş", "arched eyebrows"),
    ("Düz kaş", "straight eyebrows"), ("Doğal gür kaş", "bushy natural eyebrows"),
    ("Koyu kaş", "dark eyebrows"), ("Açık renk kaş", "light eyebrows"), ("Belirgin kaş", "defined eyebrows"),
]
FACE_SHAPE = [
    ("Oval yüz", "an oval face"), ("Yuvarlak yüz", "a round face"), ("Kalp yüz", "a heart-shaped face"),
    ("Köşeli yüz", "a square face"), ("Uzun yüz", "a long face"), ("Elmas yüz", "a diamond-shaped face"),
    ("Keskin hatlı yüz", "an angular face"), ("Dar yüz", "a narrow face"),
]
FACE_STRUCTURE = [
    ("Belirgin elmacık", "high cheekbones"), ("Çökük yanak", "hollow cheeks"),
    ("Dolgun yanak", "chubby cheeks"), ("Keskin çene hattı", "a sharp jawline"),
    ("Yumuşak çene hattı", "a soft jawline"), ("Sivri çene", "a pointed chin"),
    ("Gamzeli çene", "a cleft chin"), ("Güçlü çene", "a strong chin"), ("Küçük çene", "a small chin"),
    ("Geniş alın", "a wide forehead"), ("Küçük alın", "a small forehead"),
    ("Simetrik yüz", "a very symmetrical face"), ("Bebek yüzlü", "a baby face"),
    ("Narin hatlar", "delicate features"), ("Güçlü hatlar", "strong bold features"),
    ("Olgun hatlar", "mature facial features"), ("Uzun boyun", "a long neck"),
]
NOSE = [
    ("Küçük burun", "a small nose"), ("Kalkık burun", "an upturned nose"), ("Düz burun", "a straight nose"),
    ("Kemerli burun", "an aquiline nose"), ("Geniş burun", "a wide nose"), ("İnce burun", "a narrow nose"),
    ("Belirgin burun", "a prominent nose"), ("Düğme burun", "a button nose"),
]
LIPS = [
    ("Dolgun dudak", "full lips"), ("İnce dudak", "thin lips"), ("Geniş ağız", "a wide mouth"),
    ("Küçük ağız", "a small mouth"), ("Belirgin kupid yayı", "a defined cupid's bow"),
    ("Kalp dudak", "heart-shaped lips"), ("Parlak dudak", "glossy lips"),
    ("Kırmızı ruj", "red lipstick"), ("Nude dudak", "nude lips"), ("Koyu ruj", "dark lipstick"),
]
SKIN_TONE = [
    ("Çok açık ten", "very pale skin"), ("Porselen ten", "porcelain skin"), ("Açık ten", "fair skin"),
    ("Açık zeytin ten", "light olive skin"), ("Zeytin ten", "olive skin"), ("Altın ten", "golden skin"),
    ("Bronz ten", "tanned skin"), ("Esmer ten", "brown skin"), ("Koyu esmer ten", "deep brown skin"),
    ("Pembe alt ton", "skin with pink undertones"), ("Sıcak alt ton", "skin with warm undertones"),
    ("Güneş öpmüş ten", "sun-kissed skin"),
]
SKIN_DETAIL = [
    ("Çil", "freckles"), ("Ben (güzellik beni)", "a beauty mark"), ("Gamze", "dimples"),
    ("Pürüzsüz kusursuz cilt", "smooth flawless skin"), ("Doğal cilt dokusu", "natural skin texture"),
    ("Işıltılı nemli cilt", "glowing dewy skin"), ("Mat cilt", "matte skin"),
    ("Kızarmış yanaklar", "rosy blushing cheeks"), ("Gülme çizgileri", "laugh lines"),
    ("Burun piercingi", "a nose piercing"), ("Septum piercing", "a septum piercing"),
    ("Dövme", "visible tattoos"), ("Kaş piercingi", "an eyebrow piercing"),
]
MAKEUP = [
    ("Makyajsız", "no makeup at all"), ("Doğal makyaj", "natural makeup"), ("Hafif makyaj", "light makeup"),
    ("Yoğun makyaj", "heavy makeup"), ("Smokey göz", "smoky eye makeup"), ("Kedi eyeliner", "winged eyeliner"),
    ("Glam makyaj", "glamorous makeup"), ("Koyu dudak makyajı", "dark lip makeup"),
    ("Simli makyaj", "glitter makeup"), ("Kontürlü makyaj", "heavily contoured makeup"),
    ("Bronz makyaj", "bronzed makeup"), ("Pembe allık", "pink blush"),
    ("Gotik makyaj", "gothic makeup"), ("E-girl makyajı", "e-girl makeup"),
    ("Editoryal makyaj", "editorial avant-garde makeup"), ("Kore usulü makyaj", "korean style makeup"),
]
EXPRESSION = [
    ("Sıcak gülümseme", "a warm smile"), ("Dişleri görünen kocaman gülüş", "a big toothy smile"),
    ("Kapalı ağız gülümseme", "a closed-mouth smile"), ("Yarım gülüş (smirk)", "a smirk"),
    ("Kahkaha", "laughing"), ("Ciddi ifade", "a serious expression"), ("Nötr ifade", "a neutral expression"),
    ("Yoğun bakış", "an intense gaze"), ("Baştan çıkarıcı ifade", "a seductive expression"),
    ("Oyuncu ifade", "a playful expression"), ("Utangaç ifade", "a shy expression"),
    ("Masum ifade", "an innocent expression"), ("Kendinden emin ifade", "a confident expression"),
    ("Soğuk mesafeli ifade", "a cold distant expression"), ("Gizemli ifade", "a mysterious expression"),
    ("Melankolik ifade", "a melancholic expression"), ("Rüya gibi dalgın ifade", "a dreamy expression"),
    ("Şaşkın ifade", "a surprised expression"), ("Dudak büzme", "pouting lips"),
    ("Sakin ifade", "a calm serene expression"), ("Sert ifade", "a fierce expression"),
    ("Nazik ifade", "a kind gentle expression"), ("Muzip ifade", "a mischievous expression"),
    ("Sıkılmış ifade", "a bored expression"), ("Kibirli ifade", "an arrogant expression"),
]
POSE = [
    ("Kameraya bakıyor", "looking directly at the camera"), ("Başka yere bakıyor", "looking away from the camera"),
    ("Profilden", "in profile view"), ("Üç çeyrek açı", "in three-quarter view"),
    ("Başı yana eğik", "with her head tilted"), ("Yukarı bakıyor", "looking up"),
    ("Aşağı bakıyor", "looking down"), ("Omuz üstünden bakış", "looking over her shoulder"),
    ("Yakın plan yüz", "in an extreme close-up of her face"), ("Eli yüzünde", "with her hand on her face"),
    ("Çenesi yukarıda", "with her chin raised"),
]
AGE = [
    ("Yirmilerin başı", "a woman in her early twenties"), ("Yirmilerin ortası", "a woman in her mid twenties"),
    ("Yirmilerin sonu", "a woman in her late twenties"), ("Otuzlar", "a woman in her thirties"),
    ("Kırklar", "a woman in her forties"), ("Ellili yaşlar", "a woman in her fifties"),
    ("Genç görünümlü", "a youthful looking adult woman"), ("Olgun görünümlü", "a mature looking woman"),
]
STYLE = [
    ("Yan komşu kızı", "girl next door"), ("Zarif", "elegant"), ("Klas", "classy"),
    ("Sofistike", "sophisticated"), ("Göz alıcı", "glamorous"), ("Aykırı (edgy)", "edgy"),
    ("Gotik", "gothic"), ("Punk", "punk"), ("Grunge", "grunge"), ("Bohem", "bohemian"),
    ("Hippi", "hippie"), ("Sportif", "sporty"), ("Preppy", "preppy"), ("Minimalist", "minimalist"),
    ("Vintage", "vintage"), ("50'ler pin-up", "1950s pin-up"), ("90'lar", "1990s"), ("Y2K", "y2k"),
    ("Cottagecore", "cottagecore"), ("Dark academia", "dark academia"), ("Erkeksi (tomboy)", "tomboy"),
    ("Androjen", "androgynous"), ("Çok feminen", "very feminine"), ("Sevimli", "cute"), ("Seksi", "sexy"),
    ("Ateşli bakışlı", "sultry"), ("Temiz yüzlü (wholesome)", "wholesome"), ("İnek (nerdy)", "nerdy"),
    ("Sanatçı ruhlu", "artistic"), ("Alternatif", "alternative"), ("Rockçı", "rocker"),
    ("Manken gibi", "model-like"), ("Yüksek moda", "high fashion"), ("İş kadını", "business professional"),
    ("Zengin lüks", "rich and luxurious"), ("Toprak/doğal", "natural earthy"), ("Plaj", "beach"),
    ("Siberpunk", "cyberpunk"), ("K-pop tarzı", "k-pop idol"), ("Femme fatale", "femme fatale"),
]
ACCESSORY = [
    ("Gözlük", "wearing glasses"), ("Yuvarlak gözlük", "wearing round glasses"),
    ("Güneş gözlüğü", "wearing sunglasses"), ("Küpe", "wearing earrings"),
    ("Halka küpe", "wearing hoop earrings"), ("Kolye", "wearing a necklace"), ("Choker", "wearing a choker"),
    ("Şapka", "wearing a hat"), ("Bere", "wearing a beanie"), ("Saç bandı", "wearing a headband"),
    ("Saç tokası", "wearing a hair clip"), ("Saçında çiçek", "with a flower in her hair"),
    ("Eşarp", "wearing a scarf"), ("Kulaklık", "wearing headphones"),
]
CLOTHING = [
    ("Omzu açık kıyafet", "wearing an off-shoulder top"), ("Derin dekolte", "wearing a low neckline"),
    ("Balıkçı yaka", "wearing a turtleneck"), ("Kapüşonlu", "wearing a hoodie"), ("Blazer", "wearing a blazer"),
    ("Elbise", "wearing a dress"), ("Tişört", "wearing a t-shirt"), ("Deri ceket", "wearing a leather jacket"),
    ("Kazak", "wearing a sweater"), ("Gömlek", "wearing a button-up shirt"), ("Askılı üst", "wearing a tank top"),
    ("Gece elbisesi", "wearing an evening gown"), ("Spor kıyafet", "wearing athletic wear"),
    ("Bikini", "wearing a bikini"), ("İç çamaşırı", "wearing lingerie"), ("Siyah kıyafet", "wearing all black"),
    ("Beyaz kıyafet", "wearing white clothes"), ("Renkli kıyafet", "wearing colorful clothes"),
]
BODY = [
    ("İnce yapılı", "slim"), ("Minyon", "petite"), ("Atletik", "athletic"), ("Fit", "toned and fit"),
    ("Kıvrımlı", "curvy"), ("Dolgun hatlı", "voluptuous"), ("Kum saati", "hourglass figure"),
    ("Etli butlu", "thick"), ("Büyük beden", "plus-size"), ("Uzun boylu", "tall"),
    ("Uzun bacaklı", "long-legged"), ("İnce belli", "small-waisted"), ("Geniş kalçalı", "wide-hipped"),
    ("Büyük göğüslü", "large-busted"), ("Küçük göğüslü", "small-busted"), ("Kaslı", "muscular"),
]
PHOTO = [
    ("Stüdyo ışığı", "with studio lighting"), ("Doğal ışık", "in natural light"),
    ("Altın saat ışığı", "in golden hour light"), ("Dramatik gölgeler", "with dramatic shadows"),
    ("Yumuşak odak", "in soft focus"), ("Yüksek kontrast", "with high contrast"),
    ("Siyah beyaz", "in black and white"), ("Sıcak tonlar", "with warm color tones"),
    ("Soğuk tonlar", "with cool color tones"), ("Profesyonel çekim", "from a professional photoshoot"),
    ("Doğal an (candid)", "as a candid snapshot"), ("Selfie", "as a selfie"),
    ("Kırmızı halı", "on the red carpet"), ("Dış mekân", "outdoors"), ("İç mekân", "indoors"),
    ("Düz arka plan", "against a plain background"), ("Bulanık arka plan", "with a blurry background"),
    ("Film greni", "with film grain"), ("Yüksek çözünürlük", "in high resolution"),
    ("Neon ışık", "lit by neon lights"),
]
IMPRESSION = [
    ("Güzel", "beautiful"), ("Tatlı", "sweet"), ("Hoş", "pretty"), ("Ateşli", "hot"),
    ("Büyüleyici", "stunning"), ("Yaklaşılabilir", "approachable"), ("Göz korkutucu", "intimidating"),
    ("Sıra dışı güzellik", "unconventionally attractive"), ("Klasik güzellik", "a classic beauty"),
    ("Sıradan görünümlü", "ordinary looking"), ("Havalı", "cool"), ("Zeki görünümlü", "intelligent looking"),
    ("Sağlıklı görünümlü", "healthy looking"), ("Yorgun görünümlü", "tired looking"),
    ("Taze/dinç", "fresh-faced"), ("Asil görünümlü", "regal"), ("Tehlikeli görünümlü", "dangerous looking"),
    ("Sıcakkanlı görünümlü", "warm and friendly looking"), ("Ulaşılmaz görünümlü", "unattainable looking"),
    ("Doğal güzellik", "a natural beauty"),
]


def single(category, items, template):
    return [(category, label, template.format(phrase)) for label, phrase in items]


def build():
    c = []
    c += single("Saç rengi", HAIR_COLOR, "a photo of a woman with {} hair")
    c += single("Saç uzunluğu", HAIR_LENGTH, "a photo of a woman with {} hair")
    c += single("Saç dokusu", HAIR_TEXTURE, "a photo of a woman with {} hair")
    c += single("Saç stili", HAIR_STYLE, "a photo of a woman with {}")
    c += single("Göz", EYE_COLOR + EYE_SHAPE, "a photo of a woman with {}")
    c += single("Kaş", BROWS, "a photo of a woman with {}")
    c += single("Yüz şekli", FACE_SHAPE, "a photo of a woman with {}")
    c += single("Yüz yapısı", FACE_STRUCTURE, "a photo of a woman with {}")
    c += single("Burun", NOSE, "a photo of a woman with {}")
    c += single("Dudak", LIPS, "a photo of a woman with {}")
    c += single("Ten", SKIN_TONE, "a photo of a woman with {}")
    c += single("Cilt detayı", SKIN_DETAIL, "a photo of a woman with {}")
    c += single("Makyaj", MAKEUP, "a photo of a woman wearing {}")
    c += single("İfade", EXPRESSION, "a photo of a woman with {}")
    c += single("Poz", POSE, "a photo of a woman {}")
    c += single("Yaş izlenimi", AGE, "a photo of {}")
    c += single("Tarz", STYLE, "a photo of a woman with a {} look")
    c += single("Aksesuar", ACCESSORY, "a photo of a woman {}")
    c += single("Giyim", CLOTHING, "a photo of a woman {}")
    c += single("Vücut", BODY, "a photo of a {} woman")
    c += single("Fotoğraf", PHOTO, "a photo of a woman {}")
    c += single("Genel izlenim", IMPRESSION, "a photo of a woman who is {}")

    # Kombinasyonlar: tek başına özelliklerin toplamından farklı olabilen bileşimler.
    main_colors = HAIR_COLOR[:9]
    for (cl, cp), (ll, lp) in product(main_colors, HAIR_LENGTH):
        c.append(("Saç kombinasyonu", f"{cl}, {ll} saç", f"a photo of a woman with {lp} {cp} hair"))
    for (cl, cp), (tl, tp) in product(main_colors, HAIR_TEXTURE):
        c.append(("Saç kombinasyonu", f"{cl}, {tl} saç", f"a photo of a woman with {tp} {cp} hair"))
    for (sl, sp), (cl, cp) in product(SKIN_TONE[:9], main_colors):
        c.append(("Ten + saç", f"{sl} + {cl.lower()} saç", f"a photo of a woman with {sp} and {cp} hair"))
    for (el, ep), (cl, cp) in product(EYE_COLOR[:6], main_colors):
        c.append(("Göz + saç", f"{el} + {cl.lower()} saç", f"a photo of a woman with {ep} and {cp} hair"))
    for (fl, fp), (ll, lp) in product(FACE_SHAPE[:6], HAIR_LENGTH[1:5]):
        c.append(("Yüz + saç", f"{fl} + {ll} saç", f"a photo of a woman with {fp} and {lp} hair"))
    for (xl, xp), (al, ap) in product(EXPRESSION[:12], AGE[:4]):
        c.append(("İfade + yaş", f"{xl} · {al.lower()}", f"a photo of {ap} with {xp}"))
    for (ml, mp), (sl, sp) in product(MAKEUP[:8], SKIN_TONE[:8]):
        c.append(("Makyaj + ten", f"{ml} + {sl.lower()}", f"a photo of a woman with {sp} wearing {mp}"))
    for (bl, bp), (stl, stp) in product(BODY[:10], STYLE[:12]):
        c.append(("Vücut + tarz", f"{bl} · {stl.lower()}", f"a photo of a {bp} woman with a {stp} look"))
    for (stl, stp), (xl, xp) in product(STYLE[:14], EXPRESSION[:8]):
        c.append(("Tarz + ifade", f"{stl} · {xl.lower()}", f"a photo of a woman with a {stp} look and {xp}"))

    seen = set()
    out = []
    for category, label, prompt in c:
        if prompt in seen:
            continue
        seen.add(prompt)
        out.append({"category": category, "label": label, "prompt": prompt})
    return out


if __name__ == "__main__":
    concepts = build()
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(concepts, ensure_ascii=False, indent=0) + "\n")
    print(len(concepts), "örüntü ->", OUT)
