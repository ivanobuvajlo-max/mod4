package me.armorhud;

/**
 * Форма украшений Lumen: карпы, медуза, небесный кит, астролябия и корона созвездий.
 * Чистая геометрия без классов игры. Координаты: x вправо, y вверх, z за спину, 0 — у ног.
 */
final class DecorShapes {
    final DecorMesh solid = new DecorMesh(); // непрозрачное и полупрозрачное
    final DecorMesh glow = new DecorMesh();  // свет складывается

    float eyeX, eyeY = 2, eyeZ = 4; // камера в тех же координатах
    float tailX, tailY, tailZ;      // хвост кита в локальных координатах, для ленты
    float gain = 1f;                // сила свечения
    int accent = -1;                // цвет темы или -1: родные цвета
    boolean lite;

    private static final int MAX = 48;
    private final float[] px = new float[MAX], py = new float[MAX], pz = new float[MAX];
    private final float[] wide = new float[MAX], tall = new float[MAX];
    private final int[] paint = new int[MAX];
    private final float[] ringA = new float[48], ringB = new float[48]; // два соседних кольца тела

    void clear() {
        solid.clear();
        glow.clear();
    }

    // ---------- базовые кисти ----------

    static int argb(int a, int rgb) {
        return Math.max(0, Math.min(255, a)) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int from, int to, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) ((from >> 16 & 255) * (1 - t) + (to >> 16 & 255) * t);
        int g = (int) ((from >> 8 & 255) * (1 - t) + (to >> 8 & 255) * t);
        int b = (int) ((from & 255) * (1 - t) + (to & 255) * t);
        return r << 16 | g << 8 | b;
    }

    private int tint(int rgb, float amount) {
        return accent < 0 ? rgb : mix(rgb, accent, amount);
    }

    private static float sin(double v) {
        return (float) Math.sin(v);
    }

    private static float cos(double v) {
        return (float) Math.cos(v);
    }

    /** Свет: цвет уже умножен на прозрачность, потому что слой складывается. */
    private int light(int rgb, float alpha) {
        float k = Math.max(0f, Math.min(1f, alpha * gain));
        return 0xFF000000 | (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8
            | (int) ((rgb & 255) * k);
    }

    private void quad(float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4, int c1, int c2) {
        // Нормаль грани: диагонали дают перпендикуляр и для вырожденных граней (вершина-острие).
        float tx = x3 - x1, ty = y3 - y1, tz = z3 - z1;
        float ux = x4 - x2, uy = y4 - y2, uz = z4 - z2;
        float nx = ty * uz - tz * uy, ny = tz * ux - tx * uz, nz = tx * uy - ty * ux;
        float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl < 1.0e-6f) {
            nx = 0f;
            ny = 1f;
            nz = 0f;
        } else {
            nx /= nl;
            ny /= nl;
            nz /= nl;
        }
        solid.vertex(x1, y1, z1, 0, 0, c1, nx, ny, nz);
        solid.vertex(x2, y2, z2, 1, 0, c1, nx, ny, nz);
        solid.vertex(x3, y3, z3, 1, 1, c2, nx, ny, nz);
        solid.vertex(x4, y4, z4, 0, 1, c2, nx, ny, nz);
    }

    /** Мягкое пятно света, повёрнутое к камере. */
    void spot(float x, float y, float z, float size, int rgb, float alpha) {
        float dx = eyeX - x, dy = eyeY - y, dz = eyeZ - z;
        float rx = dz, rz = -dx;
        float rl = (float) Math.sqrt(rx * rx + rz * rz);
        if (rl < 1.0e-4f) {
            return;
        }
        rx *= size / rl;
        rz *= size / rl;
        float ux = dy * rz, uy = dz * rx - dx * rz, uz = -dy * rx;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux *= size / ul;
        uy *= size / ul;
        uz *= size / ul;
        int c = light(rgb, alpha);
        glow.vertex(x - rx - ux, y - uy, z - rz - uz, 0, 1, c);
        glow.vertex(x + rx - ux, y - uy, z + rz - uz, 1, 1, c);
        glow.vertex(x + rx + ux, y + uy, z + rz + uz, 1, 0, c);
        glow.vertex(x - rx + ux, y + uy, z - rz + uz, 0, 0, c);
    }

    /** Отрезок светящейся ленты с мягкими краями. */
    void streak(float ax, float ay, float az, float bx, float by, float bz, float w1, float w2,
            int rgb1, float a1, int rgb2, float a2) {
        float tx = bx - ax, ty = by - ay, tz = bz - az;
        float ex = eyeX - ax, ey = eyeY - ay, ez = eyeZ - az;
        float sx = ty * ez - tz * ey, sy = tz * ex - tx * ez, sz = tx * ey - ty * ex;
        float len = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (len < 1.0e-6f) {
            return;
        }
        sx /= len;
        sy /= len;
        sz /= len;
        int c1 = light(rgb1, a1), c2 = light(rgb2, a2);
        glow.vertex(ax - sx * w1, ay - sy * w1, az - sz * w1, 0f, 0.5f, c1);
        glow.vertex(ax + sx * w1, ay + sy * w1, az + sz * w1, 1f, 0.5f, c1);
        glow.vertex(bx + sx * w2, by + sy * w2, bz + sz * w2, 1f, 0.5f, c2);
        glow.vertex(bx - sx * w2, by - sy * w2, bz - sz * w2, 0f, 0.5f, c2);
    }

    /** Маленький огранённый камень. */
    private void gem(float x, float y, float z, float r, float spin, int rgb) {
        float ax = cos(spin) * r, az = sin(spin) * r, h = r * 1.6f;
        float[][] ring = {{x + ax, z + az}, {x - az, z + ax}, {x - ax, z - az}, {x + az, z - ax}};
        for (int i = 0; i < 4; i++) {
            float[] a = ring[i], b = ring[(i + 1) & 3];
            int up = argb(255, mix(rgb, 0xFFFFFF, 0.15f + 0.2f * i));
            int down = argb(255, mix(rgb, 0x101030, 0.1f + 0.12f * i));
            quad(x, y + h, z, x, y + h, z, a[0], y, a[1], b[0], y, b[1], up, up);
            quad(x, y - h, z, x, y - h, z, b[0], y, b[1], a[0], y, a[1], down, down);
        }
    }

    /**
     * Объёмное тело по точкам px/py/pz с полуширинами wide/tall.
     * Спина, бока и брюхо красятся отдельно; свет сверху даёт объём.
     */
    private void body(int count, int sides, int belly, float bellyFrom) {
        for (int i = 0; i < count; i++) {
            int prev = Math.max(0, i - 1), next = Math.min(count - 1, i + 1);
            float tx = px[next] - px[prev], tz = pz[next] - pz[prev];
            float len = (float) Math.sqrt(tx * tx + tz * tz) + 1.0e-6f;
            float rx = -tz / len, rz = tx / len;
            for (int s = 0; s < sides; s++) {
                double a = Math.PI * 2 * s / sides;
                float c = cos(a), n = sin(a);
                ringB[s * 3] = px[i] + rx * c * wide[i];
                ringB[s * 3 + 1] = py[i] + n * tall[i];
                ringB[s * 3 + 2] = pz[i] + rz * c * wide[i];
            }
            if (i > 0) {
                for (int s = 0; s < sides; s++) {
                    int t = (s + 1) % sides;
                    float height = sin(Math.PI * 2 * (s + 0.5) / sides);
                    float shade = 0.72f + 0.28f * Math.max(0, height);
                    int top1 = height < bellyFrom ? belly : paint[i - 1];
                    int top2 = height < bellyFrom ? belly : paint[i];
                    int c1 = argb(255, mix(0x0A0A18, top1, shade));
                    int c2 = argb(255, mix(0x0A0A18, top2, shade));
                    quad(ringA[s * 3], ringA[s * 3 + 1], ringA[s * 3 + 2],
                        ringA[t * 3], ringA[t * 3 + 1], ringA[t * 3 + 2],
                        ringB[t * 3], ringB[t * 3 + 1], ringB[t * 3 + 2],
                        ringB[s * 3], ringB[s * 3 + 1], ringB[s * 3 + 2], c1, c2);
                }
            }
            System.arraycopy(ringB, 0, ringA, 0, sides * 3);
        }
    }

    // ---------- спутники ----------

    /** Два карпа кои кружат друг за другом, за ними тянется свет. */
    void koi(float time) {
        koiFish(time, 0f, tint(0xF4F1EA, 0.15f), tint(0xFF6A2A, 0.8f), tint(0xFFB27A, 0.8f));
        koiFish(time, (float) Math.PI, tint(0x23202E, 0.15f), tint(0xFFC64A, 0.8f), tint(0x8FD8FF, 0.8f));
    }

    private void koiPoint(int slot, float time, float offset, float s) {
        float a = time * 0.9f + offset - s * 0.62f;
        float bend = Math.min(1f, s); // в следе изгиб не растёт
        float swim = 0.07f * bend * bend * sin(time * 7 + offset - s * 5) * Math.max(0f, 2f - s);
        float radius = 0.92f + swim;
        px[slot] = cos(a) * radius;
        pz[slot] = sin(a) * radius;
        py[slot] = 0.95f + 0.16f * sin(a * 2 + offset);
    }

    private void koiFish(float time, float offset, int base, int patch, int aura) {
        int count = lite ? 8 : 12, sides = lite ? 6 : 10;
        for (int i = 0; i < count; i++) {
            float s = i / (float) (count - 1);
            koiPoint(i, time, offset, s);
            float r = 0.014f + 0.082f * (float) Math.pow(Math.sin(Math.PI * (0.16 + 0.8 * s)), 1.3) * (1 - 0.45f * s);
            wide[i] = r * 0.82f;
            tall[i] = r;
            // Пятна стоят на месте на теле и не мигают.
            paint[i] = sin(s * 13 + offset * 3) > 0.25f ? patch : base;
        }
        body(count, sides, mix(base, 0xFFFFFF, 0.25f), -0.6f);

        // Голова: закруглённый нос и глаза.
        float hx = px[0] - px[1], hz = pz[0] - pz[1];
        float hl = (float) Math.sqrt(hx * hx + hz * hz);
        hx /= hl;
        hz /= hl;
        gem(px[0], py[0], pz[0], wide[0] * 0.95f, (float) Math.atan2(hz, hx), paint[0]);
        for (int side = -1; side <= 1; side += 2) {
            float ex = px[1] - hz * side * (wide[1] + 0.004f), ez = pz[1] + hx * side * (wide[1] + 0.004f);
            gem(ex, py[1] + 0.022f, ez, 0.012f, 0, 0x08080C);
            spot(ex, py[1] + 0.028f, ez, 0.014f, 0xFFFFFF, 0.9f);
            // Грудные плавники машут.
            float flap = 0.04f * sin(time * 5 + side);
            float bx = px[3], by = py[3] - 0.03f, bz = pz[3];
            float ox = -hz * side, oz = hx * side;
            quad(bx + ox * 0.05f, by, bz + oz * 0.05f,
                bx + ox * 0.17f - hx * 0.05f, by - 0.03f + flap, bz + oz * 0.17f - hz * 0.05f,
                bx + ox * 0.15f - hx * 0.13f, by - 0.05f + flap, bz + oz * 0.15f - hz * 0.13f,
                bx + ox * 0.04f - hx * 0.09f, by, bz + oz * 0.04f - hz * 0.09f,
                argb(215, patch), argb(70, base));
        }
        // Пышный вуалевый хвост: две лопасти с волной.
        float tx = px[count - 1] - px[count - 2], tz = pz[count - 1] - pz[count - 2];
        float tl = (float) Math.sqrt(tx * tx + tz * tz);
        tx /= tl;
        tz /= tl;
        float ex = px[count - 1], ey = py[count - 1], ez = pz[count - 1];
        for (int dir = -1; dir <= 1; dir += 2) {
            float wave = 0.07f * sin(time * 7 + offset - 6 + dir * 0.5f);
            float mx = ex + tx * 0.13f - tz * wave * 0.5f, mz = ez + tz * 0.13f + tx * wave * 0.5f;
            float fx = ex + tx * 0.27f - tz * wave, fz = ez + tz * 0.27f + tx * wave;
            quad(ex, ey, ez, mx, ey + dir * 0.11f, mz, fx, ey + dir * 0.15f, fz, fx - tx * 0.06f, ey + dir * 0.015f,
                fz - tz * 0.06f, argb(230, patch), argb(60, base));
            streak(mx, ey + dir * 0.11f, mz, fx, ey + dir * 0.15f, fz, 0.012f, 0.004f, aura, 0.7f, aura, 0f);
        }
        // Спинной плавник.
        for (int i = 2; i < count / 2 + 1; i++) {
            quad(px[i], py[i] + tall[i], pz[i], px[i + 1], py[i + 1] + tall[i + 1], pz[i + 1],
                px[i + 1], py[i + 1] + tall[i + 1] + 0.035f, pz[i + 1], px[i], py[i] + tall[i] + 0.05f, pz[i],
                argb(190, patch), argb(120, patch));
        }
        spot(px[3], py[3], pz[3], 0.3f, aura, 0.28f);
        // Световой след по пройденному пути.
        float lx = ex, ly = ey, lz = ez;
        for (int i = 1; i <= 14; i++) {
            koiPoint(MAX - 1, time, offset, 1f + i * 0.17f);
            float fade = 1 - i / 15f;
            streak(lx, ly, lz, px[MAX - 1], py[MAX - 1], pz[MAX - 1], 0.04f * fade, 0.04f * (fade - 0.07f),
                aura, 0.55f * fade, aura, 0.55f * (fade - 0.07f));
            if (i % 3 == 0) {
                float tw = 0.5f + 0.5f * sin(time * 4 + i * 2.1f);
                spot(px[MAX - 1], py[MAX - 1] + 0.05f * sin(i + time), pz[MAX - 1], 0.02f + 0.015f * tw,
                    0xFFFFFF, fade * tw);
            }
            lx = px[MAX - 1];
            ly = py[MAX - 1];
            lz = pz[MAX - 1];
        }
    }

    /** Медуза-фонарик плывёт у правого плеча: купол дышит, щупальца отстают. */
    void jelly(float time) {
        float pulse = sin(time * 2.6f);
        float cx = 0.85f + 0.06f * sin(time * 0.7f), cy = 1.78f + 0.09f * sin(time * 1.3f - 0.8f), cz = 0.15f;
        float radius = 0.2f * (1 + 0.1f * pulse), height = 0.2f * (1 - 0.14f * pulse);
        int rose = tint(0xFF7AD9, 0.9f), sky = tint(0x7AE4FF, 0.55f);
        int rows = lite ? 4 : 7, sides = lite ? 10 : 18;
        spot(cx, cy + height * 0.3f, cz, radius * 2.3f, rose, 0.35f);
        spot(cx, cy + height * 0.35f, cz, radius * 0.65f, 0xFFF2C8, 0.5f); // огонёк внутри
        for (int r = 0; r < rows; r++) {
            double t1 = Math.PI * 0.54 * r / rows, t2 = Math.PI * 0.54 * (r + 1) / rows;
            float r1 = radius * sin(t1), y1 = cy + height * cos(t1);
            float r2 = radius * sin(t2), y2 = cy + height * cos(t2);
            float f = r / (float) rows;
            for (int s = 0; s < sides; s++) {
                double a = Math.PI * 2 * s / sides, b = Math.PI * 2 * (s + 1) / sides;
                int alpha = 70 + (int) (90 * f) + (s % 3 == 0 ? 35 : 0);
                quad(cx + cos(a) * r1, y1, cz + sin(a) * r1, cx + cos(b) * r1, y1, cz + sin(b) * r1,
                    cx + cos(b) * r2, y2, cz + sin(b) * r2, cx + cos(a) * r2, y2, cz + sin(a) * r2,
                    argb(alpha, mix(0xFFFFFF, sky, f * 1.6f)), argb(alpha + 15, mix(sky, rose, f)));
            }
        }
        // Волнистая светящаяся кромка.
        float lip = radius * sin(Math.PI * 0.54), low = cy + height * cos(Math.PI * 0.54);
        tailX = cx;
        tailY = low;
        tailZ = cz; // нижняя точка колокола: от неё тянется лента
        int edge = lite ? 16 : 32;
        for (int s = 0; s < edge; s++) {
            double a = Math.PI * 2 * s / edge, b = Math.PI * 2 * (s + 1) / edge;
            float ya = low + 0.012f * sin(a * 8 + time * 3), yb = low + 0.012f * sin(b * 8 + time * 3);
            streak(cx + cos(a) * lip, ya, cz + sin(a) * lip, cx + cos(b) * lip, yb, cz + sin(b) * lip,
                0.018f, 0.018f, rose, 0.9f, rose, 0.9f);
        }
        int arms = lite ? 5 : 9, parts = lite ? 6 : 11;
        for (int i = 0; i < arms; i++) {
            double a = Math.PI * 2 * i / arms;
            float lx = cx + cos(a) * lip * 0.75f, ly = low, lz = cz + sin(a) * lip * 0.75f;
            float length = 0.46f + 0.2f * (i % 3) / 2f;
            for (int k = 1; k <= parts; k++) {
                float f = k / (float) parts, prev = (k - 1) / (float) parts;
                float nx = cx + cos(a) * lip * (0.75f - 0.35f * f) + 0.07f * f * sin(time * 2.2f - f * 4 + i);
                float nz = cz + sin(a) * lip * (0.75f - 0.35f * f) + 0.07f * f * cos(time * 1.9f - f * 4 + i * 2);
                float ny = low - length * f * (1 + 0.08f * pulse);
                streak(lx, ly, lz, nx, ny, nz, 0.014f * (1 - prev * 0.6f), 0.014f * (1 - f * 0.6f),
                    mix(rose, sky, prev), 0.85f * (1 - prev), mix(rose, sky, f), 0.85f * (1 - f));
                lx = nx;
                ly = ny;
                lz = nz;
            }
        }
    }

    private void whalePoint(int slot, float time, float s) {
        float a = time * 0.34f - s * 0.66f;
        px[slot] = cos(a) * 1.5f;
        pz[slot] = sin(a) * 1.5f;
        py[slot] = 2.3f + 0.12f * sin(a * 2) + 0.09f * s * sin(time * 2.2f - s * 3.2f);
    }

    /** Небесный кит медленно обходит владельца по большому кругу и роняет звёзды. */
    void whale(float time) {
        int count = lite ? 9 : 15, sides = lite ? 8 : 12;
        int back = tint(0x2B3F9E, 0.6f), belly = tint(0xCFE4FF, 0.3f), aura = tint(0x6FB8FF, 0.8f);
        for (int i = 0; i < count; i++) {
            float s = i / (float) (count - 1) * 1.07f - 0.07f;
            whalePoint(i, time, s);
            float r = 0.022f + 0.16f * (float) Math.pow(Math.max(0, Math.sin(Math.PI * (0.07 + s * 0.93))), 0.6) * (1 - 0.3f * s);
            wide[i] = r;
            tall[i] = r * 0.86f;
            paint[i] = mix(back, 0x161C52, s);
        }
        body(count, sides, belly, -0.35f);
        float hx = px[0] - px[1], hz = pz[0] - pz[1];
        float hl = (float) Math.sqrt(hx * hx + hz * hz);
        hx /= hl;
        hz /= hl;
        float flap = sin(time * 2.2f);
        for (int side = -1; side <= 1; side += 2) {
            float ox = -hz * side, oz = hx * side;
            spot(px[1] + ox * (wide[1] + 0.008f), py[1], pz[1] + oz * (wide[1] + 0.008f), 0.028f, 0xFFFFFF, 1f);
            // Длинные плавники-крылья.
            float bx = px[4], by = py[4] - 0.05f, bz = pz[4], w = wide[4];
            quad(bx + ox * w * 0.8f, by, bz + oz * w * 0.8f,
                bx + ox * 0.46f - hx * 0.13f, by - 0.11f + flap * 0.11f, bz + oz * 0.46f - hz * 0.13f,
                bx + ox * 0.42f - hx * 0.27f, by - 0.14f + flap * 0.11f, bz + oz * 0.42f - hz * 0.27f,
                bx + ox * w * 0.7f - hx * 0.13f, by, bz + oz * w * 0.7f - hz * 0.13f,
                argb(255, back), argb(225, mix(back, aura, 0.5f)));
            // Созвездие на боку.
            for (int i = 3; i < count - 2; i += 2) {
                float tw = 0.55f + 0.45f * sin(time * 3 + i * 1.7f + side);
                spot(px[i] + ox * wide[i] * 1.02f, py[i] + 0.02f * sin(i * 2.3f),
                    pz[i] + oz * wide[i] * 1.02f, 0.022f + 0.012f * tw, 0xBFF4FF, tw);
            }
        }
        // Хвостовые лопасти.
        float ex = px[count - 1], ey = py[count - 1], ez = pz[count - 1];
        tailX = ex;
        tailY = ey;
        tailZ = ez;
        float tx = ex - px[count - 2], tz = ez - pz[count - 2];
        float tl = (float) Math.sqrt(tx * tx + tz * tz);
        tx /= tl;
        tz /= tl;
        float lift = 0.07f * sin(time * 2.2f - 3.6f);
        for (int side = -1; side <= 1; side += 2) {
            float ox = -tz * side, oz = tx * side;
            float fx = ex + tx * 0.25f + ox * 0.29f, fz = ez + tz * 0.25f + oz * 0.29f;
            quad(ex, ey, ez, ex + tx * 0.06f + ox * 0.17f, ey + lift * 0.6f, ez + tz * 0.06f + oz * 0.17f,
                fx, ey + lift, fz, ex + tx * 0.11f, ey + lift * 0.5f, ez + tz * 0.11f,
                argb(255, back), argb(215, mix(back, aura, 0.6f)));
            streak(ex, ey, ez, fx, ey + lift, fz, 0.008f, 0.02f, aura, 0.2f, aura, 0.8f);
        }
        spot(px[4], py[4], pz[4], 0.55f, aura, 0.22f);
        int stars = lite ? 10 : 26;
        for (int i = 0; i < stars; i++) {
            float age = (time * 0.35f + i / (float) stars) % 1f;
            whalePoint(MAX - 1, time, 1f + age * 2.6f);
            float tw = 0.6f + 0.4f * sin(time * 5 + i * 3f);
            spot(px[MAX - 1] + 0.16f * sin(i * 7.3f), py[MAX - 1] - age * 0.35f + 0.1f * sin(i * 3.1f),
                pz[MAX - 1] + 0.16f * cos(i * 5.7f), (0.02f + 0.025f * (i % 3 == 0 ? 1 : 0)) * (1 - age * 0.5f),
                i % 4 == 0 ? 0xFFE9A8 : aura, (1 - age) * tw);
        }
    }

    // ---------- украшения игрока ----------

    /** Астролябия за спиной: три кольца вращаются на разных осях, по внешнему идут камни. */
    void astrolabe(float time, float drop) {
        float cy = 1.22f - drop;
        int gold = tint(0xFFD27A, 0.85f), ice = tint(0x9AD8FF, 0.6f);
        spot(0, cy, 0.44f, 0.5f, gold, 0.16f);
        float[] radius = {0.66f, 0.51f, 0.36f};
        for (int ring = 0; ring < 3; ring++) {
            float spin = time * (ring == 1 ? -0.7f : 0.45f + ring * 0.25f);
            float tilt = 0.34f * sin(time * 0.6f + ring * 2.1f), turn = 0.34f * cos(time * 0.5f + ring * 1.7f);
            float r = radius[ring];
            int parts = lite ? 24 : 44;
            float lx = 0, ly = 0, lz = 0, ix = 0, iy = 0, iz = 0;
            for (int i = 0; i <= parts; i++) {
                float a = spin + (float) (Math.PI * 2 * i / parts);
                float x = cos(a) * r, y = sin(a) * r, z = 0.45f + x * sin(turn) * 0.6f + y * sin(tilt) * 0.6f;
                float in = 1 - 0.024f / r;
                if (i > 0 && i % 11 != 0) { // разрывы показывают вращение
                    quad(lx, ly + cy, lz, x, y + cy, z, x * in, y * in + cy, z, ix, iy + cy, iz,
                        argb(255, mix(gold, 0xFFFFFF, 0.5f * Math.max(0, sin(a * 2)))),
                        argb(255, mix(gold, 0x6A3A18, 0.35f)));
                    streak(lx, ly + cy, lz, x, y + cy, z, 0.022f, 0.022f, gold, 0.45f, gold, 0.45f);
                }
                if (i % (parts / 4) == 2) {
                    spot(x, y + cy, z, 0.025f, 0xFFFFFF, 0.8f);
                }
                lx = x;
                ly = y;
                lz = z;
                ix = x * in;
                iy = y * in;
                iz = z;
            }
        }
        float tilt = 0.34f * sin(time * 0.6f), turn = 0.34f * cos(time * 0.5f);
        for (int i = 0; i < 3; i++) {
            float a = time * 0.9f + (float) (Math.PI * 2 * i / 3);
            float x = cos(a) * 0.66f, y = sin(a) * 0.66f, z = 0.45f + x * sin(turn) * 0.6f + y * sin(tilt) * 0.6f;
            gem(x, y + cy, z, 0.038f, time * 2 + i, ice);
            spot(x, y + cy, z, 0.13f, ice, 0.6f);
        }
    }

    /** Корона созвездий: звёзды над головой соединены тонкими лучами, спереди — месяц. */
    void crown(float time, float drop) {
        int stars = 8;
        float cy = 2.13f - drop + 0.02f * sin(time * 1.6f);
        int gold = tint(0xFFE3A0, 0.85f), violet = tint(0xB59CFF, 0.7f);
        float lx = 0, ly = 0, lz = 0;
        for (int i = 0; i <= stars; i++) {
            int k = i % stars;
            float a = time * 0.45f + (float) (Math.PI * 2 * k / stars);
            float x = cos(a) * 0.37f, z = sin(a) * 0.37f, y = cy + (k % 2 == 0 ? 0.11f : 0f);
            if (i > 0) {
                streak(lx, ly, lz, x, y, z, 0.009f, 0.009f, violet, 0.85f, violet, 0.85f);
                float t = (time * 0.6f + i * 0.13f) % 1f; // искра бежит по линии
                spot(lx + (x - lx) * t, ly + (y - ly) * t, lz + (z - lz) * t, 0.022f, 0xFFFFFF, sin(Math.PI * t));
            }
            if (i < stars) {
                float tw = 0.75f + 0.25f * sin(time * 3 + k * 2.4f);
                float size = k % 2 == 0 ? 0.027f : 0.018f;
                gem(x, y, z, size, time + k, gold);
                spot(x, y, z, size * 4, gold, 0.55f * tw);
                streak(x, y - size * 4, z, x, y, z, 0.001f, 0.009f, gold, 0f, gold, tw);
                streak(x, y, z, x, y + size * 4.5f, z, 0.009f, 0.001f, gold, tw, gold, 0f);
            }
            lx = x;
            ly = y;
            lz = z;
        }
        // Месяц надо лбом.
        float px0 = 0, py0 = 0, qx = 0, qy = 0;
        for (int i = 0; i <= 14; i++) {
            float t = i / 14f;
            float a = (float) (Math.PI * (1.08 + 0.84 * t));
            float x = cos(a) * 0.13f, y = cy + 0.19f + sin(a) * 0.13f;
            float ix = cos(a) * (0.13f - 0.042f * sin(Math.PI * t)), iy = cy + 0.19f + sin(a) * (0.13f - 0.042f * sin(Math.PI * t));
            if (i > 0) {
                quad(px0, py0, -0.37f, x, y, -0.37f, ix, iy, -0.37f, qx, qy, -0.37f,
                    argb(255, mix(gold, 0xFFFFFF, 0.3f)), argb(255, gold));
                streak(px0, py0, -0.37f, x, y, -0.37f, 0.02f, 0.02f, gold, 0.5f, gold, 0.5f);
            }
            px0 = x;
            py0 = y;
            qx = ix;
            qy = iy;
        }
    }
}
