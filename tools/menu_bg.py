"""Собирает фон главного меню из частей tools/menu_bg.partNN в PNG-текстуру.

Запуск: python3 tools/menu_bg.py
"""
import base64
import io
from pathlib import Path
from PIL import Image, ImageEnhance, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/armorhud/textures/gui/menu_bg.png"


def main():
    parts = sorted((ROOT / "tools").glob("menu_bg.part*"))
    if not parts:
        raise SystemExit("menu_bg.part* files are missing in tools/")
    b64 = "".join(p.read_text().strip() for p in parts)
    img = Image.open(io.BytesIO(base64.b64decode(b64))).convert("RGB")
    img = img.resize((960, 540), Image.LANCZOS).filter(ImageFilter.GaussianBlur(14))
    img = ImageEnhance.Brightness(img).enhance(0.85)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    img.save(OUT, "PNG")
    print("menu background:", OUT, img.size)


if __name__ == "__main__":
    main()
