# Текстуры свечения (свет складывается: чёрное прозрачно).
# 512x512 и дизеринг перед квантованием: плавные градиенты без полос и ступенек.
# Запуск: python3 tools/glow.py
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
FX = ROOT / "src/main/resources/assets/armorhud/textures/fx"
rng = np.random.default_rng(7)

n = 512
y, x = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1
r = np.hypot(x, y)
edge = np.clip((1 - r) * 3, 0, 1)


def save(name, v):
    v = np.clip(v, 0, 1) * 255
    v = np.clip(v + rng.random(v.shape) - .5, 0, 255)  # дизеринг против бандинга
    alpha = np.full_like(v, 255)
    FX.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.dstack([v] * 3 + [alpha]).astype(np.uint8)).save(FX / f"{name}.png", optimize=True)


save('glow', (np.exp(-(r / .12) ** 2) + .55 / (1 + (r / .17) ** 2) * np.clip(1 - r, 0, 1) + .14 * np.exp(-(r / .6) ** 2)) * edge)
rays = lambda a, b, l: np.exp(-(a / .012) ** 2 - (np.abs(b) / l) ** 1.4)
d1, d2 = (x + y) / 1.414, (x - y) / 1.414
save('star', (np.exp(-(r / .09) ** 2) + .3 * np.exp(-(r / .25) ** 2) + .9 * (rays(x, y, .55) + rays(y, x, .55)) + .35 * (rays(d1, d2, .28) + rays(d2, d1, .28))) * edge)
d = r - .78
save('ring', (np.exp(-(d / .018) ** 2) + .55 * np.exp(-(d / .08) ** 2) + .3 * np.exp(-((d + .14) / .16) ** 2)) * np.clip((1 - r) * 12, 0, 1))
save('beam', (np.exp(-(x / .13) ** 2) + .45 / (1 + (x / .3) ** 2)) * np.clip((1 - np.abs(x)) * 2.5, 0, 1))
print("glow textures:", ", ".join(p.name for p in sorted(FX.glob("*.png"))))
