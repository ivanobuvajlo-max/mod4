# Маски для стекла: круг и кант с бликами (светлее сверху слева и снизу справа).
# Запуск: python3 tools/ui.py
import json
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
UI = ROOT / "src/main/resources/assets/armorhud/textures/ui"
rng = np.random.default_rng(11)

n = 128
y, x = np.mgrid[0:n, 0:n] + .5 - n / 2
r = np.hypot(x, y)


def save(name, a):
    UI.mkdir(parents=True, exist_ok=True)
    p = UI / f"{name}.png"
    w = np.full_like(a, 255)
    alpha = np.clip(np.clip(a, 0, 1) * 255 + rng.random(a.shape) - .5, 0, 255)  # дизеринг против бандинга
    Image.fromarray(np.dstack([w, w, w, alpha]).astype(np.uint8)).save(p, optimize=True)
    (p.with_name(p.name + ".mcmeta")).write_text(json.dumps({"texture": {"blur": True, "clamp": True}}), encoding="utf-8")


save('disc', np.clip((64 - r) / 1.6, 0, 1))
light = ((x + y) / (1.414 * np.maximum(r, 1))) ** 2
save('rim', np.clip((64 - r) / 1.5, 0, 1) * np.clip((r - 58.5) / 2, 0, 1) * (.3 + .7 * light ** 1.5))
print("ui masks: disc, rim")
