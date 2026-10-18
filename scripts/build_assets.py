"""CI: APK'ya gömülecek dosyaları hazırlar ve filtreleri gerçek görsellerde sınar.

1. CLIP görüntü modelini assets/clip/ altına koyar (metin modeli APK'ya girmez).
2. concepts.json ve filters.json'daki prompt'ların metin vektörlerini hesaplayıp
   assets/text/*.f32 (float32, little-endian, satır başına 512) olarak yazar.
3. CelebA-HQ adresini doğrular; 300 görselde filtreleri çalıştırıp istatistik basar.

Kullanım: python3 scripts/build_assets.py <assets_dir>
"""
import io
import json
import sys
import urllib.request
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import numpy as np
import onnxruntime as ort
from PIL import Image
from tokenizers import Tokenizer

CLIP_BASE = "https://huggingface.co/Xenova/clip-vit-base-patch32/resolve/main"
# DatasetImporter.kt ile aynı adres.
ROWS_URL = "https://datasets-server.huggingface.co/rows?dataset=korexyz/celeba-hq-256x256&config=default&split=train"
CACHE = Path("build/clip-cache")
MEAN = np.array([0.48145466, 0.4578275, 0.40821073], dtype=np.float32)
STD = np.array([0.26862954, 0.26130258, 0.27577711], dtype=np.float32)


def fetch(url: str) -> bytes:
    with urllib.request.urlopen(url, timeout=300) as response:
        return response.read()


def cached(path: str) -> Path:
    target = CACHE / Path(path).name
    if not target.exists():
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(fetch(f"{CLIP_BASE}/{path}"))
    return target


def normalize(v: np.ndarray) -> np.ndarray:
    return v / np.linalg.norm(v, axis=-1, keepdims=True)


class TextEncoder:
    def __init__(self):
        self.tokenizer = Tokenizer.from_file(str(cached("tokenizer.json")))
        self.session = ort.InferenceSession(str(cached("onnx/text_model_quantized.onnx")))
        self.inputs = {i.name for i in self.session.get_inputs()}
        ids = self.tokenizer.encode("a photo of a cat").ids
        assert ids == [49406, 320, 1125, 539, 320, 2368, 49407], ids

    def __call__(self, text: str) -> np.ndarray:
        ids = np.array([self.tokenizer.encode(text).ids[:77]], dtype=np.int64)
        feed = {"input_ids": ids}
        if "attention_mask" in self.inputs:
            feed["attention_mask"] = np.ones_like(ids)
        names = [o.name for o in self.session.get_outputs()]
        out = self.session.run(None, feed)
        return normalize(out[names.index("text_embeds")][0] if "text_embeds" in names else out[0][0])


def preprocess(data: bytes) -> np.ndarray:
    image = Image.open(io.BytesIO(data)).convert("RGB")
    scale = 224 / min(image.size)
    image = image.resize((max(224, round(image.width * scale)), max(224, round(image.height * scale))), Image.BILINEAR)
    left, top = (image.width - 224) // 2, (image.height - 224) // 2
    pixels = (np.asarray(image.crop((left, top, left + 224, top + 224)), dtype=np.float32) / 255 - MEAN) / STD
    return pixels.transpose(2, 0, 1)[None]


def filter_vectors(spec, embeddings):
    """filters.f32 satır sırası: her filtre için önce keep, sonra reject prompt'ları."""
    out, row = [], 0
    for f in spec["filters"]:
        keep = embeddings[row:row + len(f["keep"])]
        row += len(f["keep"])
        reject = embeddings[row:row + len(f["reject"])]
        row += len(f["reject"])
        out.append((f["reason"], normalize(keep.mean(0)), normalize(reject.mean(0)), f["threshold"]))
    return out


def p_reject(embedding, keep, reject, scale):
    logits = scale * np.array([embedding @ keep, embedding @ reject])
    return float(np.exp(logits[1] - logits.max()) / np.exp(logits - logits.max()).sum())


def reject_reason(embedding, filters, scale):
    for reason, keep, reject, threshold in filters:
        if p_reject(embedding, keep, reject, scale) > threshold:
            return reason
    return None


def main() -> None:
    assets = Path(sys.argv[1])

    clip_dir = assets / "clip"
    clip_dir.mkdir(parents=True, exist_ok=True)
    vision_path = cached("onnx/vision_model_quantized.onnx")
    (clip_dir / vision_path.name).write_bytes(vision_path.read_bytes())

    encoder = TextEncoder()
    text_dir = assets / "text"
    text_dir.mkdir(parents=True, exist_ok=True)

    concepts = json.loads((assets / "concepts.json").read_text())
    concept_vectors = np.stack([encoder(c["prompt"]) for c in concepts]).astype("<f4")
    concept_vectors.tofile(text_dir / "concepts.f32")
    print("örüntü vektörleri:", concept_vectors.shape)

    spec = json.loads((assets / "filters.json").read_text())
    prompts = [p for f in spec["filters"] for p in f["keep"] + f["reject"]]
    filter_embeddings = np.stack([encoder(p) for p in prompts]).astype("<f4")
    filter_embeddings.tofile(text_dir / "filters.f32")
    print("filtre vektörleri:", filter_embeddings.shape)

    # Gerçek görsellerde filtre istatistikleri (bilgi amaçlı; build'i yalnızca adres bozuksa kırar).
    rows = []
    for offset in range(0, 300, 100):
        rows += json.loads(fetch(f"{ROWS_URL}&offset={offset}&length=100"))["rows"]
    print("veri seti alanları:", sorted(rows[0]["row"].keys()))
    with ThreadPoolExecutor(max_workers=16) as pool:
        images = list(pool.map(lambda r: fetch(r["row"]["image"]["src"]), rows))

    vision = ort.InferenceSession(str(vision_path))
    input_name = vision.get_inputs()[0].name
    names = [o.name for o in vision.get_outputs()]
    filters = filter_vectors(spec, filter_embeddings)
    reasons = Counter()
    by_label = Counter()
    women_scores = {f[0]: [] for f in filters}
    for row, data in zip(rows, images):
        out = vision.run(None, {input_name: preprocess(data)})
        embedding = normalize(out[names.index("image_embeds")][0] if "image_embeds" in names else out[0][0])
        reason = reject_reason(embedding, filters, spec["logitScale"])
        reasons[reason or "KEPT"] += 1
        label = row["row"].get("label")
        by_label[(label, reason or "KEPT")] += 1
        if label == 0:
            for name, keep, reject, _ in filters:
                women_scores[name].append(p_reject(embedding, keep, reject, spec["logitScale"]))
    print("filtre sonuçları (300 görsel):", dict(reasons))
    print("etiket x sonuç (0=kadın, 1=erkek):", {f"{k[0]}/{k[1]}": v for k, v in sorted(by_label.items(), key=str)})
    # Her filtrenin, kadın etiketli görsellerde tek başına uygulandığında P(reject) dağılımı.
    for name, values in women_scores.items():
        q = np.quantile(values, [0.5, 0.75, 0.9, 0.95, 0.99]) if values else []
        print(f"kadın P(reject) {name}: medyan/75/90/95/99 =", " ".join(f"{v:.3f}" for v in q))


if __name__ == "__main__":
    main()
