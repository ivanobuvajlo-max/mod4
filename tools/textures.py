"""Берёт ванильные текстуры, красит сердечки в фиолетовый и обводит инструменты."""
import io, json, re, sys, zipfile, colorsys, urllib.request
from pathlib import Path
from PIL import Image

VERSION = "1.21.11"
OUT = Path("src/main/resources")
TOOL = re.compile(r"assets/minecraft/textures/item/"
                  r"((\w+_(sword|pickaxe|axe|shovel|hoe|spear|spear_in_hand))|bow(_pulling_\d)?|"
                  r"crossbow_\w+|trident|mace|fishing_rod(_cast)?|shears)\.png$")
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

def outline(img):
    big = img.resize((img.width * 2, img.height * 2), Image.NEAREST)
    src, out = big.load(), big.copy()
    dst = out.load()
    for x in range(big.width):
        for y in range(big.height):
            if src[x, y][3]:
                continue
            near = ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1))
            if any(0 <= i < big.width and 0 <= j < big.height and src[i, j][3] for i, j in near):
                t = (x + y) / (big.width + big.height)  # переход от бирюзового к розовому
                dst[x, y] = (int(60 + 195 * t), int(240 - 160 * t), 255, 255)
    return out

count = 0
with zipfile.ZipFile(io.BytesIO(client_jar())) as jar:
    for name in jar.namelist():
        effect = purple if HEART.match(name) else None
        if effect:
            target = OUT / name
            target.parent.mkdir(parents=True, exist_ok=True)
            effect(Image.open(io.BytesIO(jar.read(name))).convert("RGBA")).save(target)
            count += 1
print("textures:", count)
if count == 0:
    sys.exit("no textures found")
