"""CI: APK'ya gömülecek CLIP modelini indirir ve CelebA-HQ adresinin çalıştığını doğrular.

Görseller APK'ya gömülmez; uygulama ilk açılışta cihazda indirir.
Kullanım: python3 scripts/fetch_assets.py <assets_dir>
"""
import json
import sys
import urllib.request
from pathlib import Path

CLIP_BASE = "https://huggingface.co/Xenova/clip-vit-base-patch32/resolve/main"
CLIP_FILES = ["onnx/vision_model_quantized.onnx", "onnx/text_model_quantized.onnx", "vocab.json", "merges.txt"]
# DatasetImporter.kt ile aynı adres.
ROWS_URL = "https://datasets-server.huggingface.co/rows?dataset=korexyz/celeba-hq-256x256&config=default&split=train"


def main() -> None:
    clip_dir = Path(sys.argv[1]) / "clip"
    clip_dir.mkdir(parents=True, exist_ok=True)
    for path in CLIP_FILES:
        target = clip_dir / Path(path).name
        with urllib.request.urlopen(f"{CLIP_BASE}/{path}", timeout=300) as response:
            target.write_bytes(response.read())
        print("clip:", path, target.stat().st_size)

    with urllib.request.urlopen(f"{ROWS_URL}&offset=0&length=1", timeout=60) as response:
        row = json.load(response)["rows"][0]
    src = row["row"]["image"]["src"]
    with urllib.request.urlopen(src, timeout=60) as response:
        size = len(response.read())
    print("dataset adresi çalışıyor, örnek görsel:", size, "bayt")


if __name__ == "__main__":
    main()
