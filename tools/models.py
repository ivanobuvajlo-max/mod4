"""Объёмные модели оружия из кубиков: python3 tools/models.py. Камни и руны светятся."""
import json, math
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/armorhud"

def mix(a, b, k):
    k = max(0.0, min(1.0, k))
    return tuple(int(x + (y - x) * k) for x, y in zip(a, b))

WHITE, BLACK = (255, 255, 255), (14, 10, 22)

# Форма задаётся в координатах вдоль клинка: t 0..1, v — поперёк (минус — верхняя кромка).
def blade(t, v, kind, start, end):
    u = (t - start) / (end - start)
    if not 0 <= u <= 1:
        return None
    mid, wide = 0.0, 2.3
    tip = min(1.0, (1 - u) * 4.2)
    low = high = None
    if kind == "flame":
        mid = math.sin(u * 17) * .7
    elif kind == "jag":
        wide = 2.2 + ((u * 7) % 1) * 1.3
    elif kind == "broad":
        wide = 3.1 + .5 * math.sin(u * 3.14)
    elif kind == "katana":
        mid, wide = -math.sin(u * 2.6) * 2.0, 1.7
    elif kind == "leaf":
        wide = 1.7 + 1.9 * math.sin(math.pi * min(1, u * 1.1))
    elif kind == "needle":
        wide = 2.6 - 1.2 * u
    elif kind == "machete":
        low, high = -(2 + u * 3.6), 2.2
    elif kind == "knife":
        low, high = -2.7, 2.7 * min(1, (1 - u) * 1.7)
    low = -wide * tip if low is None else low * min(1, tip * 1.3)
    high = wide * tip if high is None else high * tip
    d = v - mid
    if not low - .2 <= d <= high + .2:
        return None
    if d < low + 1:
        return ("edge_hi", .2)
    if d > high - 1:
        return ("edge_lo", .2)
    if abs(d) < .6 and .08 < u < .78:
        return ("rune", .62) if int(u * 19) % 3 else ("ridge", .55)
    return ("body%d" % min(2, int(u * 3)), .42)

def guard(t, v, kind, at):
    a, s = abs(v), (t - at) * 34  # s — вдоль клинка в пикселях
    if kind == "wings":
        curve = (a / 8) ** 2 * 4
        if a <= 8 and abs(s - curve) <= 2.2 * (1 - a / 10):
            return ("trim", .95) if s - curve > .7 else ("metal", .85)
    elif kind == "horns":
        curve = -(a / 7) ** 2 * 3 + max(0, a - 5) * 1.9
        if a <= 7.5 and abs(s - curve) <= 1.5:
            return ("trim", .9) if a > 5.5 else ("metal", .85)
    elif kind == "cross":
        if a <= 6.5 and abs(s) <= 1.1:
            return ("metal", .85)
        if 5 < a <= 7.6 and abs(s) <= 2:
            return ("trim", 1.0)
    elif kind == "spikes":
        if a <= 7 and abs(s) <= 1.2 + (2.4 if int(a) % 3 == 0 and a > 2 else 0):
            return ("trim", .7) if abs(s) > 1.2 else ("metal", .9)
    elif kind == "ring":
        r = math.hypot(s, v)
        if 2.4 <= r <= 4.4:
            return ("trim", 1.0) if r > 3.6 else ("metal", .85)
    elif kind == "small":
        if a <= 3.4 and abs(s) <= 1.1:
            return ("metal", .9)

def sword(kind, guard_kind, start=.34, end=1.0, grip=.08):
    def shape(t, v):
        gem = math.hypot((t - (start - .025)) * 40, v)
        if gem <= 1.7:
            return ("gem_hi", 1.45) if v < -.4 else ("gem", 1.35)
        pommel = math.hypot((t - grip) * 40, v)
        if pommel <= 1.3:
            return ("gem", 1.2)
        if pommel <= 2.6:
            return ("trim", .95)
        part = guard(t, v, guard_kind, start - .025)
        if part:
            return part
        if grip < t < start - .02 and abs(v) <= 1.25:
            return ("wrap", .72) if int(t * 46 + v * .9) % 3 == 0 else ("grip", .6)
        return blade(t, v, kind, start, end)
    return shape

def shaft(t, v, end):
    if .05 <= t <= .12 and abs(v) <= 1.8:
        return ("trim", .9)
    if .05 <= t <= end and abs(v) <= 1.05:
        if .14 < t < .36:
            return ("wrap", .7) if int(t * 46 + v * .9) % 3 == 0 else ("grip", .6)
        return ("wood", .55) if v < 0 else ("wood_lo", .55)

def head(kind):
    def shape(t, v):
        a = abs(v)
        x = (t - .74) * 42  # вдоль древка в пикселях
        part = None
        if kind == "hammer" and abs(x) <= 4.6 and a <= 7:
            if a > 5.3:
                part = ("edge_hi" if v < 0 else "edge_lo", 1.9)
            elif abs(x) > 3.4:
                part = ("trim", 2.0)
            elif math.hypot(x, v) < 1.8:
                part = ("gem", 2.2)
            else:
                part = ("body1", 1.6)
        elif kind == "claw" and -12 <= v <= 4:
            c = 4 - (v / 12) ** 2 * 9
            w = 2.3 * (1 - max(0, -v - 5) / 8)
            if abs(x - c) <= w:
                part = ("edge_hi", .3) if x - c > w - .9 else ("body1", .8 if v > -5 else .5)
                if math.hypot(x - c, v) < 1.5:
                    part = ("gem", 1.3)
        elif kind == "cleaver" and -10 <= v <= 1 and -7 <= x <= 5:
            if v < -8.6:
                part = ("edge_hi", .2)
            elif math.hypot(x - 2.5, v + 5.5) < 1.2:
                part = None
                return None
            elif abs(x + 1) < .7 and -7 < v < -2:
                part = ("rune", .75)
            else:
                part = ("body%d" % min(2, int((x + 7) / 4)), .6)
        elif kind == "battleaxe" and 1 <= a <= 10:
            half = 1.6 + (a / 10) ** 2 * 6
            if abs(x) <= half:
                if a > 8.6 or abs(x) > half - .9:
                    part = ("edge_hi" if v < 0 else "edge_lo", .25)
                elif abs(a - 5) < .7:
                    part = ("rune", .75)
                else:
                    part = ("body1", .6)
        elif kind == "club":
            w = 2 + (t - .48) * 9
            if .48 <= t <= .92 and a <= w:
                part = ("trim", 1.9) if int(t * 24) % 4 == 0 else ("body%d" % min(2, int(a)), 1.5 - a * .12)
            elif .54 <= t <= .9 and a <= w + 2.4 and int(t * 36) % 4 == 0:
                part = ("edge_hi", .5)
        if part:
            return part
        if kind == "battleaxe" and math.hypot(x, v) < 1.8:
            return ("gem", 1.3)
        return shaft(t, v, .96 if kind == "battleaxe" else .56 if kind == "club" else .8)
    return shape

# цвета клинка, рукояти и камня: (основной, акцент)
def palette(base, gem):
    dark = mix(base, BLACK, .45)
    return {"body0": mix(base, BLACK, .32), "body1": mix(base, BLACK, .14), "body2": base,
            "edge_hi": mix(base, WHITE, .72), "edge_lo": mix(base, BLACK, .55),
            "ridge": dark, "rune": mix(gem, WHITE, .35), "gem": gem, "gem_hi": mix(gem, WHITE, .75),
            "metal": mix(dark, (60, 62, 84), .7), "trim": mix(gem, (120, 100, 90), .45),
            "grip": (38, 28, 40), "wrap": mix(gem, BLACK, .45),
            "wood": (112, 74, 48), "wood_lo": (76, 48, 36)}

GLOW = {"rune", "gem", "gem_hi"}

def voxels(shape):
    cells = {}
    for x in range(32):
        for y in range(32):
            up = 31 - y
            part = shape((x + up) / 62, (x - up) / 1.414)
            if part:
                cells[x, up] = (part[0], round(part[1], 2))
    return cells

def boxes(cells):
    """Склеивает соседние одинаковые пиксели в прямоугольники."""
    left = dict(cells)
    while left:
        x, y = min(left)
        key = left[x, y]
        w = 1
        while left.get((x + w, y)) == key:
            w += 1
        h = 1
        while all(left.get((x + i, y + h)) == key for i in range(w)):
            h += 1
        for i in range(w):
            for j in range(h):
                del left[x + i, y + j]
        yield x, y, w, h, key

def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")), encoding="utf-8")

def model(key, shape, colors):
    names = list(colors)
    img = Image.new("RGBA", (32, 32))
    for i, n in enumerate(names):
        img.paste(colors[n] + (255,), (i % 16 * 2, i // 16 * 2, i % 16 * 2 + 2, i // 16 * 2 + 2))
    png = ROOT / f"textures/item/{key}.png"
    png.parent.mkdir(parents=True, exist_ok=True)
    img.save(png)
    png.with_name(png.name + ".mcmeta").unlink(missing_ok=True)
    elements = []
    for x, y, w, h, (part, depth) in boxes(voxels(shape)):
        i = names.index(part)
        uv = [i % 16 + .25, i // 16 + .25, i % 16 + .75, i // 16 + .75]
        e = {"from": [x / 2, y / 2, round(8 - depth / 2, 3)],
             "to": [(x + w) / 2, (y + h) / 2, round(8 + depth / 2, 3)],
             "faces": {f: {"texture": "#p", "uv": uv} for f in ("north", "south", "east", "west", "up", "down")}}
        if part in GLOW:
            e["light_emission"] = 15
        elements.append(e)
    write(ROOT / f"models/item/{key}.json", {"parent": "minecraft:item/handheld",
          "textures": {"p": f"armorhud:item/{key}", "particle": f"armorhud:item/{key}"}, "elements": elements})
    write(ROOT / f"items/{key}.json", {"model": {"type": "minecraft:model", "model": f"armorhud:item/{key}"}})

# Десять PvP-мечей: порядок как в Models.PVP_NAMES.
PVP = [("straight", "wings", (110, 196, 236), (80, 230, 255)), ("flame", "horns", (232, 112, 44), (255, 190, 50)),
       ("leaf", "cross", (176, 32, 48), (255, 70, 90)), ("needle", "ring", (140, 90, 214), (214, 130, 255)),
       ("katana", "small", (60, 82, 180), (90, 150, 255)), ("leaf", "horns", (52, 168, 108), (90, 255, 160)),
       ("straight", "wings", (206, 214, 232), (170, 200, 255)), ("jag", "spikes", (150, 20, 32), (255, 40, 60)),
       ("broad", "spikes", (78, 42, 112), (200, 80, 255)), ("flame", "ring", (48, 176, 176), (80, 255, 230))]
WEAPONS = {"knife": sword("knife", "small", .42, .82, .14), "machete": sword("machete", "small", .32, .95),
           "katana": sword("katana", "ring", .3, 1.0, .05), "hammer": head("hammer"), "claw": head("claw"),
           "cleaver": head("cleaver"), "battleaxe": head("battleaxe"), "club": head("club")}
SKINS = {"wooden": ((150, 106, 62), (240, 170, 80)), "stone": ((136, 138, 146), (150, 190, 220)),
         "copper": ((200, 112, 78), (90, 230, 190)), "iron": ((200, 204, 214), (90, 180, 255)),
         "golden": ((236, 186, 52), (255, 90, 60)), "diamond": ((70, 206, 200), (190, 120, 255)),
         "netherite": ((82, 70, 80), (255, 110, 40)), "obsidian": ((76, 52, 108), (196, 90, 255)),
         "blood": ((142, 30, 42), (255, 50, 60)), "frost": ((138, 184, 216), (130, 240, 255)),
         "shadow": ((60, 62, 78), (230, 40, 70))}

# ---- PvP-мечи: плоские текстуры 128×128, игра сама придаёт им толщину ----
# клинок (тёмный, средний, светлый), гарда, камень, вид гарды
PVP128 = [
    ((34, 0, 4), (112, 6, 16), (214, 52, 56), (30, 24, 28), (176, 14, 28), 2),
    ((168, 36, 8), (248, 112, 26), (255, 236, 200), (34, 28, 34), (255, 84, 50), 0),
    ((92, 0, 14), (206, 20, 36), (255, 130, 130), (32, 30, 36), (230, 30, 50), 2),
    ((66, 40, 120), (158, 122, 226), (244, 232, 255), (44, 34, 66), (190, 110, 255), 3),
    ((12, 22, 74), (48, 84, 190), (170, 200, 255), (24, 24, 38), (60, 120, 255), 1),
    ((4, 78, 48), (30, 178, 106), (200, 255, 222), (30, 46, 40), (40, 232, 130), 3),
    ((112, 124, 156), (200, 210, 232), (255, 255, 255), (62, 66, 92), (190, 214, 255), 0),
    ((70, 0, 6), (168, 8, 20), (255, 96, 88), (30, 20, 26), (255, 30, 46), 1),
    ((24, 8, 44), (86, 34, 140), (214, 150, 255), (16, 12, 24), (176, 66, 255), 1),
    ((0, 74, 86), (20, 178, 182), (204, 255, 250), (26, 44, 52), (40, 232, 222), 2),
]

def sword128(dark, main, light, metal, gem, style):
    img = Image.new("RGBA", (128, 128))
    px = img.load()
    for x in range(128):
        for y in range(128):
            gx, up = (x + .5) / 4, 32 - (y + .5) / 4
            s, v = (gx + up) / 1.414 - 2.2, (gx - up) / 1.414  # вдоль меча и поперёк
            a, color = abs(v), None
            # клинок: короткий, прямой, с острым концом
            if 14.5 <= s <= 37.5:
                wide = min(2.45, (37.5 - s) * .62)
                if a <= wide:
                    k = (s - 14.5) / 23
                    color = mix(main, light, k * .55) if v < 0 else mix(dark, main, .25 + k * .5)
                    if a < .28:
                        color = mix(color, light, .55)
                    if v < -wide + .55:
                        color = mix(color, (255, 255, 255), .7)
                    if v > wide - .5:
                        color = mix(color, BLACK, .35)
                    if -1.6 < v < -.8 and (19 < s < 24 or 29 < s < 31):
                        color = mix(color, (255, 255, 255), .6)
            # гарда
            g = s - 13.6
            if style in (0, 1):  # крылья, опущенные к рукояти
                line = -((a / 8.6) ** 1.8) * 4.2
                half = 2.1 * max(0, 1 - a / 10.2) + .25
                spike = style == 1 and 4.2 < a < 5.8 and 0 < g - line < half + (.8 - abs(a - 5)) * 2.6
                inside = a <= 9 and (abs(g - line) <= half or spike)
            elif style == 2:  # прямая перекладина с наконечниками
                line = 0
                inside = (a <= 7.6 and abs(g) <= 1.3) or (6 < a <= 8.8 and abs(g) <= 2.3 - abs(a - 7.4) * .5)
            else:  # рога вверх
                line = (a / 7.4) ** 2.4 * 3.6
                inside = a <= 7.6 and abs(g - line) <= 1.9 * max(0, 1 - a / 10) + .15
            if inside:
                color = mix(metal, (255, 255, 255), .28) if g - line > .55 else mix(metal, BLACK, .35) if g - line < -.7 else metal
            # камень в центре гарды
            d = abs(s - 13.6) + a
            if d <= 1.9:
                color = mix(gem, (255, 255, 255), .8) if v < -.3 and s > 13.6 else gem if d < 1.3 else mix(gem, BLACK, .45)
            # рукоять с обмоткой
            if 6.6 <= s < 12 and a <= 1.25 and d > 1.9:
                band = int((s + v * .55) * 1.25) % 3 == 0
                color = mix(metal, (255, 255, 255), .22) if band else mix(metal, BLACK, .3 + max(0, v) * .15)
            # круглое навершие
            r = math.hypot(s - 4.4, v)
            if r <= 2.75:
                color = mix(metal, (255, 255, 255), .2) if r > 1.9 and v - (s - 4.4) < 0 else metal
                if r <= 1.7:
                    color = mix(gem, (255, 255, 255), .85) if math.hypot(s - 5, v + .6) < .7 else mix(gem, BLACK, max(0, v - s + 4.4) * .25)
            if color:
                px[x, y] = color + (255,)
    # толстый тёмный контур
    solid = {(x, y) for x in range(128) for y in range(128) if px[x, y][3]}
    for x in range(128):
        for y in range(128):
            if (x, y) not in solid and any((x + i, y + j) in solid for i in range(-2, 3) for j in range(-2, 3) if abs(i) + abs(j) <= 1):
                px[x, y] = (12, 9, 18, 255)
    return img

def flat(key, img):
    png = ROOT / f"textures/item/{key}.png"
    img.save(png, optimize=True)
    write(ROOT / f"models/item/{key}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"armorhud:item/{key}"}})
    write(ROOT / f"items/{key}.json", {"model": {"type": "minecraft:model", "model": f"armorhud:item/{key}"}})

if __name__ == "__main__":
    for i, spec in enumerate(PVP128):
        flat("pvp_%02d" % (i + 1), sword128(*spec))
    for name, shape in WEAPONS.items():
        for skin, (base, gem) in SKINS.items():
            model(f"{name}_{skin}", shape, palette(base, gem))
