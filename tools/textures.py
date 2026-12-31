"""Берёт ванильные текстуры из клиентского jar и красит сердечки в фиолетовый.

Запуск: python3 tools/textures.py [путь_к_client.jar]
Без аргумента jar скачивается с серверов Mojang для версии VERSION.
Результат кладётся в src/main/resources (пути не зависят от текущей папки).
"""
import io
import json
import re
import sys
import zipfile
import colorsys
import urllib.request
from pathlib import Path

from PIL import Image

VERSION = "1.21.11"
OUT = Path(__file__).resolve().parent.parent / "src/main/resources"
HEART = re.compile(r"assets/minecraft/textures/gui/sprites/hud/heart/(hardcore_)?(full|half)(_blinking)?\.png$")


def client_jar():
    if len(sys.argv) > 1:
        return Path(sys.argv[1]).read_bytes()
    get = lambda url: urllib.request.urlopen(url, timeout=120).read()
    manifest = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
    url = next(v["url"] for v in manifest["versions"] if v["id"] == VERSION)
    return get(json.loads(get(url))["downloads"]["client"]["url"])


def purple(img):
    px = img.load()
    for x in range(img.width):
        for y in range(img.height):
            r, g, b, a = px[x, y]
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if a and s > 0.3:
                r, g, b = (round(c * 255) for c in colorsys.hsv_to_rgb(0.77, s * 0.9, v))
                px[x, y] = (r, g, b, a)
    return img


def main():
    count = 0
    with zipfile.ZipFile(io.BytesIO(client_jar())) as jar:
        for name in jar.namelist():
            if HEART.match(name):
                target = OUT / name
                target.parent.mkdir(parents=True, exist_ok=True)
                purple(Image.open(io.BytesIO(jar.read(name))).convert("RGBA")).save(target, optimize=True)
                count += 1
    print("textures:", count)
    if count == 0:
        sys.exit("no textures found")


if __name__ == "__main__":
    main()
