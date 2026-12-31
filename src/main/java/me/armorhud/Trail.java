package me.armorhud;

import com.mojang.blaze3d.vertex.VertexFormat;
import me.armorhud.core.ThemeEngine;
import me.armorhud.render.CircleLut;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Линия, которая вьётся за игроком: 8 форм, 7 расцветок, анимация. */
public class Trail {
    public static final String[] STYLES = {"Выкл", "Лента", "Неон", "Двойная", "Волна", "ДНК", "Молния", "Искры", "Кометы", "Тройная", "Пунктир", "Фантомы", "Сферы", "Энерголиния"};
    public static final String[] COLORS = {"Как тема", "Радуга", "Свой", "Градиент", "Огонь", "Лёд", "Закат"};

    public static int style = 0;
    public static int color = 0;
    public static int hue = 280;   // свой цвет и начало градиента
    public static int hue2 = 190;  // конец градиента
    public static int length = 900; // мс
    public static int width = 100;  // %
    public static boolean sparks = true; // искры за лентой
    public static int speed = 100;  // скорость анимации, %

    /** Кольцевой буфер точек: 64 хватает на самую длинную линию (2 с при 20 тиках). */
    private static final int MAX = 64;
    private static final double[] PX = new double[MAX], PY = new double[MAX], PZ = new double[MAX];
    private static final long[] TIME = new long[MAX];
    private static int head; // самая старая точка
    private static int size;
    // Путь этого кадра.
    private static final double[] X = new double[MAX + 1], Y = new double[MAX + 1], Z = new double[MAX + 1];
    private static final float[] AGES = new float[MAX + 1];
    /** Нити предыдущего и текущего шага: до 7 нитей по три координаты. */
    private static final double[][] STRANDS = new double[2][7 * 3];

    /** Предыдущее сечение ленты: положение, полувысота, цвет и яркость. */
    private static float lastPx, lastPy, lastPz, lastHalf, lastAlpha;
    private static int lastRgb;
    private static RenderLayer ribbonLayer;

    private static double anim;
    private static long animAt = System.currentTimeMillis();

    public static void clear() {
        head = 0;
        size = 0;
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (style == 0 || client.world == null || player == null || player.isInvisible() || player.isSpectator()) {
            clear();
            return;
        }
        double x = player.getX(), y = player.getY(), z = player.getZ();
        if (size > 0) {
            int last = (head + size - 1) % MAX;
            double dx = PX[last] - x, dy = PY[last] - y, dz = PZ[last] - z;
            double moved = dx * dx + dy * dy + dz * dz;
            if (moved > 64) {
                clear(); // телепорт или смена мира: не тянем линию через весь мир
            } else if (moved < 0.0025) {
                return; // сдвиг меньше 0.05 блока — новая точка не нужна
            }
        }
        if (size == MAX) {
            head = (head + 1) % MAX;
            size--;
        }
        int at = (head + size) % MAX;
        PX[at] = x;
        PY[at] = y;
        PZ[at] = z;
        TIME[at] = System.currentTimeMillis();
        size++;
    }

    public static void render(MinecraftClient client, float delta) {
        long now = System.currentTimeMillis();
        anim += Math.min(100, now - animAt) / 1000.0 * speed / 100.0;
        animAt = now;
        while (size > 0 && now - TIME[head] > length) {
            head = (head + 1) % MAX;
            size--;
        }

        ClientPlayerEntity player = client.player;
        if (style == 0 || size < 2 || player.isInvisible() || player.isSpectator()
                || client.options.getPerspective().isFirstPerson()) {
            return;
        }

        // Последняя точка обгоняет модель, поэтому вместо неё берём положение этого кадра.
        int count = 0;
        for (int i = 0; i < size - 1; i++) {
            int at = (head + i) % MAX;
            AGES[count] = (now - TIME[at]) / (float) length;
            X[count] = PX[at];
            Y[count] = PY[at];
            Z[count] = PZ[at];
            count++;
        }
        AGES[count] = 0f;
        X[count] = MathHelper.lerp((double) delta, player.lastRenderX, player.getX());
        Y[count] = MathHelper.lerp((double) delta, player.lastRenderY, player.getY());
        Z[count] = MathHelper.lerp((double) delta, player.lastRenderZ, player.getZ());
        count++;

        if (style >= 11) {
            fancy(player, count);
            return;
        }
        int steps = Polish.lite() ? 2 : 4;
        int segments = count - 1;
        BufferBuilder ribbon = null;
        float bloom = 0f;
        if (style == 1) {
            if (ribbonLayer == null) {
                ribbonLayer = RenderLayers.energySwirl(Identifier.of("armorhud", "textures/fx/white.png"), 0f, 0f);
            }
            ribbon = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
                VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
            bloom = Glow.on() ? Math.min(1.5f, BloomFx.level()) : 0f;
        }
        for (int s = 0; s <= segments * steps; s++) {
            int i = Math.min(s / steps, segments - 1);
            double t = (s - i * steps) / (double) steps;
            int a = Math.max(0, i - 1), b = i, c = i + 1, d = Math.min(segments, i + 2);
            double x = curve(X[a], X[b], X[c], X[d], t);
            double y = curve(Y[a], Y[b], Y[c], Y[d], t);
            double z = curve(Z[a], Z[b], Z[c], Z[d], t);
            float age = (float) (AGES[i] + (AGES[i + 1] - AGES[i]) * t);
            if (ribbon != null) {
                slice(ribbon, x, y, z, age, s > 0, bloom);
                continue;
            }

            // Поперёк пути: нужно для форм, которые расходятся в стороны.
            double dx = X[c] - X[b];
            double dy = Y[c] - Y[b];
            double dz = Z[c] - Z[b];
            double flat = Math.sqrt(dx * dx + dz * dz);
            double sx = flat < 0.001 ? 0 : -dz / flat;
            double sz = flat < 0.001 ? 0 : dx / flat;

            double[] current = STRANDS[s & 1];
            int strands = strands(current, x, y, z, sx, sz, s / (double) steps, age);
            if (s > 0 && dx * dx + dy * dy + dz * dz > 0.0001) {
                draw(STRANDS[(s - 1) & 1], current, strands, s, age);
            }
        }
        if (ribbon != null) {
            var built = ribbon.endNullable();
            if (built != null) {
                EffectBloom.draw(ribbonLayer, built);
            }
            if (sparks && !Polish.lite()) {
                sparkle(now);
            }
        }
    }

    /** Редкие искры за спиной: место и разброс считаются из времени точки, состояния нет. */
    private static void sparkle(long now) {
        BufferBuilder b = Fx.begin();
        for (int i = 0; i < size; i++) {
            int at = (head + i) % MAX;
            float age = (now - TIME[at]) / (float) length;
            double pick = rnd(TIME[at]);
            if (age >= 1f || pick > 0.6) {
                continue;
            }
            double sx = rnd(TIME[at] + 17) - 0.5, sy = rnd(TIME[at] + 43), sz = rnd(TIME[at] + 71) - 0.5;
            double twinkle = 0.7 + 0.3 * Math.sin(now / 70.0 + pick * 40);
            double k = (1 - age) * Math.min(1f, age * 6f) * twinkle;
            double x = PX[at] + sx * (0.5 + age * 0.5), y = PY[at] + 0.35 + sy * 1.1 + age * 0.35;
            double z = PZ[at] + sz * (0.5 + age * 0.5);
            double s = (0.035 + 0.035 * sy) * (1 - age * 0.7) * width / 100.0;
            Fx.sprite(b, x, y, z, s * 2.2, 0, colorAt(age), k * 0.6);
            Fx.sprite(b, x, y, z, s * 0.7, 0, 0xFFFFFF, k);
        }
        Fx.end(b, Fx.soft());
    }

    private static double rnd(long n) {
        long v = n * 0x9E3779B97F4A7C15L;
        return ((v ^ v >>> 29) >>> 40) / (double) (1 << 24);
    }

    /** Фантомы, цепочка сфер и энергетическая линия по тому же пути. */
    private static void fancy(ClientPlayerEntity player, int count) {
        double wide = width / 100.0;
        if (style == 13) {
            BufferBuilder b = Fx.begin();
            int segments = count - 1;
            double px = 0, py = 0, pz = 0;
            float pa = 1f;
            for (int s = 0; s <= segments * 4; s++) {
                int i = Math.min(s / 4, segments - 1);
                double t = (s - i * 4) / 4.0;
                int a = Math.max(0, i - 1), d = Math.min(segments, i + 2);
                double x = curve(X[a], X[i], X[i + 1], X[d], t);
                double y = curve(Y[a], Y[i], Y[i + 1], Y[d], t) + 0.9;
                double z = curve(Z[a], Z[i], Z[i + 1], Z[d], t);
                float age = (float) (AGES[i] + (AGES[i + 1] - AGES[i]) * t);
                if (s > 0) {
                    double k0 = Math.max(0, 1 - pa), k1 = Math.max(0, 1 - age);
                    Fx.seg(b, px, py, pz, x, y, z, 0.16 * wide, 0.16 * wide, colorAt(pa), colorAt(age), k0 * 0.45, k1 * 0.45);
                    Fx.seg(b, px, py, pz, x, y, z, 0.035 * wide, 0.035 * wide, 0xFFFFFF, 0xFFFFFF, k0, k1);
                }
                px = x;
                py = y;
                pz = z;
                pa = age;
            }
            Fx.end(b, Fx.solid());
            return;
        }
        boolean orbs = style == 12;
        BufferBuilder b = Fx.begin();
        int copies = orbs ? 16 : Polish.lite() ? 4 : 7;
        for (int n = 1; n <= copies; n++) {
            float age = n / (float) (copies + 1);
            // Точки берём через равные доли возраста между соседними записями пути.
            int i = 0;
            while (i < count - 2 && AGES[i + 1] > age) {
                i++;
            }
            float span = AGES[i] - AGES[i + 1];
            if (age > AGES[i] || span <= 0f) {
                continue; // путь ещё не такой длинный
            }
            double t = (AGES[i] - age) / span;
            double x = X[i] + (X[i + 1] - X[i]) * t;
            double y = Y[i] + (Y[i + 1] - Y[i]) * t;
            double z = Z[i] + (Z[i + 1] - Z[i]) * t;
            double fade = 1 - age;
            int rgb = colorAt(age);
            if (orbs) {
                double s = 0.24 * wide * (0.3 + 0.7 * fade);
                Fx.sprite(b, x, y + 0.9, z, s, 0, rgb, fade);
                Fx.sprite(b, x, y + 0.9, z, s * 0.35, 0, 0xFFFFFF, fade);
            } else {
                double yaw = Math.atan2(-(X[i + 1] - X[i]), Z[i + 1] - Z[i]);
                // Фаза шага привязана к точке мира, поэтому поза фантома не меняется.
                double swing = Math.sin((x + z) * 2.6) * 0.75;
                phantom(b, x, y, z, yaw, swing, rgb, fade * fade * 0.32);
            }
        }
        Fx.end(b, orbs ? Fx.soft() : Fx.solid());
    }

    /** Силуэт модели игрока из шести частей. */
    private static void phantom(BufferBuilder b, double x, double y, double z, double yaw, double swing,
            int rgb, double k) {
        double cos = Math.cos(yaw), sin = Math.sin(yaw);
        double px = 0.9375 / 16.0; // пиксель модели в блоках
        limb(b, x, y, z, cos, sin, 0, 28 * px, 4 * px, 8 * px, 4 * px, 0, rgb, k);
        limb(b, x, y, z, cos, sin, 0, 18 * px, 4 * px, 6 * px, 2 * px, 0, rgb, k);
        for (int side = -1; side <= 1; side += 2) {
            limb(b, x, y, z, cos, sin, side * 6 * px, 22 * px, 2 * px, -12 * px, 2 * px, side * swing, rgb, k);
            limb(b, x, y, z, cos, sin, side * 2 * px, 12 * px, 2 * px, -12 * px, 2 * px, -side * swing, rgb, k);
        }
    }

    /**
     * Коробка части тела. Для конечностей len отрицательный (висит от шарнира) и качается на swing;
     * для головы и тела len — полувысота вокруг центра со знаком плюс.
     */
    private static void limb(BufferBuilder b, double x, double y, double z, double cos, double sin,
            double offset, double pivot, double hw, double len, double hd, double swing, int rgb, double k) {
        double from = len < 0 ? 0 : -len, to = len;
        double sc = Math.cos(swing), ss = Math.sin(swing);
        for (int face = 0; face < 6; face++) {
            for (int v = 0; v < 4; v++) {
                double u = v == 1 || v == 2 ? 1 : -1, w = v >= 2 ? 1 : -1;
                int axis = face / 2;
                double sign = face % 2 == 0 ? -1 : 1;
                double lx = axis == 0 ? sign : u;
                double ly = axis == 1 ? sign : axis == 0 ? u : w;
                double lz = axis == 2 ? sign : w;
                double bx = lx * hw, by = ly < 0 ? from : to, bz = lz * hd;
                double ry = by * sc - bz * ss, rz = by * ss + bz * sc;
                double sx = offset + bx;
                // Края граней ярче у верхних вершин: получается объёмный контур.
                Fx.p(b, x + sx * cos - rz * sin, y + pivot + ry, z + sx * sin + rz * cos, rgb, v < 2 ? k : k * 0.45);
            }
        }
    }

    /**
     * Очередное сечение объёмной ленты и полоса от прошлого к нему. Слой складывает свет, поэтому
     * чёрные края вершин дают мягкую кромку, а затухание яркости — растворение хвоста.
     */
    private static void slice(BufferBuilder b, double x, double y, double z, float age, boolean join, float bloom) {
        float px = (float) (x - Glow.eyeX()), py = (float) (y + 0.9 - Glow.eyeY()), pz = (float) (z - Glow.eyeZ());
        float left = Math.max(0f, 1f - age);
        float tail = left * (float) Math.sqrt(left);
        float start = Math.min(1f, 0.3f + age * 7f); // у спины не обрывается резко
        float distance = (float) Math.sqrt(px * px + py * py + pz * pz);
        float near = Math.max(0f, Math.min(1f, (distance - 0.7f) / 1.6f)); // не застилает камеру
        float alpha = CombatFocus.scale(0.55f * tail * start * near);
        float half = 0.46f * (width / 100f) * (0.06f + 0.94f * left * (2f - left) * (float) Math.sqrt(left));
        int rgb = colorAt(age);
        if (join) {
            band(b, px, py, pz, half, alpha, rgb, 0.65f, 1f);
            band(b, px, py, pz, half, alpha, rgb, 0.75f, 0.28f); // плотная сердцевина
            flat(b, px, py, pz, half, alpha, rgb);
            if (bloom > 0f) {
                band(b, px, py, pz, half, alpha, rgb, 0.2f * bloom, 1.8f);
            }
        }
        lastPx = px;
        lastPy = py;
        lastPz = pz;
        lastHalf = half;
        lastAlpha = alpha;
        lastRgb = rgb;
    }

    /** Половины ленты вверх и вниз от середины; gain и wide задают ореол Bloom. */
    private static void band(BufferBuilder b, float x, float y, float z, float half, float alpha, int rgb,
            float gain, float wide) {
        for (int side = -1; side <= 1; side += 2) {
            corner(b, lastPx, lastPy, lastPz, lastRgb, lastAlpha * gain);
            corner(b, lastPx, lastPy + side * lastHalf * wide, lastPz, lastRgb, 0f);
            corner(b, x, y + side * half * wide, z, rgb, 0f);
            corner(b, x, y, z, rgb, alpha * gain);
        }
    }

    /** Горизонтальный слой: даёт объём, когда камера смотрит на ленту сверху или сзади. */
    private static void flat(BufferBuilder b, float x, float y, float z, float half, float alpha, int rgb) {
        float dx = x - lastPx, dz = z - lastPz;
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0e-4f) {
            return;
        }
        float sx = -dz / len * 0.7f, sz = dx / len * 0.7f;
        for (int side = -1; side <= 1; side += 2) {
            corner(b, lastPx, lastPy, lastPz, lastRgb, lastAlpha * 0.45f);
            corner(b, lastPx + side * sx * lastHalf, lastPy, lastPz + side * sz * lastHalf, lastRgb, 0f);
            corner(b, x + side * sx * half, y, z + side * sz * half, rgb, 0f);
            corner(b, x, y, z, rgb, alpha * 0.45f);
        }
    }

    private static void corner(BufferBuilder b, float x, float y, float z, int rgb, float alpha) {
        float k = Math.max(0f, Math.min(1f, alpha));
        b.vertex(x, y, z)
            .color((int) ((rgb >> 16 & 255) * k), (int) ((rgb >> 8 & 255) * k), (int) ((rgb & 255) * k), 255)
            .texture(0.5f, 0.5f)
            .overlay(0, 10)
            .light(240, 240)
            .normal(0f, 1f, 0f);
    }

    /** Сглаживание Катмулла — Рома: линия идёт через точки плавной дугой. */
    static double curve(double a, double b, double c, double d, double t) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t
            + (3 * b - a - 3 * c + d) * t * t * t);
    }

    /** Пишет точки всех нитей в одном месте пути и возвращает их число. */
    private static int strands(double[] out, double x, double y, double z, double sx, double sz,
            double along, float age) {
        double wide = width / 100.0;
        double wave = along * 1.6 - anim * 8;
        switch (style) {
            case 1: {
                int count = Polish.lite() ? 4 : 7;
                for (int k = 0; k < count; k++) {
                    double h = 0.9 + (k / (count - 1.0) - 0.5) * 0.9 * wide * (1 - age * 0.5);
                    put(out, k, x, y + h, z);
                }
                return count;
            }
            case 3:
                put(out, 0, x + sx * 0.3 * wide, y + 1.3, z + sz * 0.3 * wide);
                put(out, 1, x - sx * 0.3 * wide, y + 1.3, z - sz * 0.3 * wide);
                return 2;
            case 4: {
                double up = 0.9 + CircleLut.sin(wave) * 0.35 * wide;
                put(out, 0, x, y + up, z);
                put(out, 1, x, y + 1.8 - up, z);
                return 2;
            }
            case 5: {
                double r = 0.35 * wide;
                double cos = CircleLut.cos(wave) * r;
                double sin = CircleLut.sin(wave) * r;
                put(out, 0, x + sx * cos, y + 0.9 + sin, z + sz * cos);
                put(out, 1, x - sx * cos, y + 0.9 - sin, z - sz * cos);
                return 2;
            }
            case 6: {
                // Изломы меняются несколько раз в секунду.
                double seed = Math.floor(anim * 14) * 7.31 + Math.floor(along * 2) * 3.77;
                double side = (noise(seed) - 0.5) * 0.6 * wide;
                double up = (noise(seed + 11.3) - 0.5) * 0.6 * wide;
                put(out, 0, x + sx * side, y + 0.9 + up, z + sz * side);
                return 1;
            }
            case 9:
                put(out, 0, x, y + 0.9 - 0.45 * wide, z);
                put(out, 1, x, y + 0.9, z);
                put(out, 2, x, y + 0.9 + 0.45 * wide, z);
                return 3;
            default:
                put(out, 0, x, y + 0.9, z);
                return 1;
        }
    }

    private static void put(double[] out, int k, double x, double y, double z) {
        out[k * 3] = x;
        out[k * 3 + 1] = y;
        out[k * 3 + 2] = z;
    }

    private static double noise(double seed) {
        double v = Math.sin(seed) * 43758.5453;
        return v - Math.floor(v);
    }

    private static void draw(double[] from, double[] to, int strands, int step, float age) {
        float alpha = Math.max(0f, 1f - age);
        int rgb = colorAt(age);
        float thick = width / 100f;

        if (style == 10 && step / 3 % 2 == 0) {
            return; // разрыв пунктира
        }
        if (style == 7) {
            // Искры: редкие чёрточки, разлетающиеся вокруг пути.
            if (step % 2 == 0) {
                for (int k = 0; k < 3; k++) {
                    double seed = step * 13.1 + k * 57.7 + Math.floor(anim * 6);
                    double x = to[0] + (noise(seed) - 0.5) * 0.7;
                    double y = to[1] + (noise(seed + 1) - 0.5) * 0.9;
                    double z = to[2] + (noise(seed + 2) - 0.5) * 0.7;
                    Lines.line(x, y, z, x, y + 0.06, z, rgb, alpha, 6f * thick);
                }
            }
            return;
        }
        if (style == 8) {
            // Кометы: тонкий след, по которому бегут яркие сгустки.
            double head = ((step / 16.0 - anim * 1.5) % 1.0 + 1.0) % 1.0;
            link(from, to, 0, rgb, alpha * 0.25f, 3f * thick);
            if (head < 0.3) {
                link(from, to, 0, rgb, alpha, (float) (3 + head * 30) * thick);
            }
            return;
        }
        for (int k = 0; k < strands; k++) {
            if (style == 2) {
                link(from, to, k, rgb, alpha * 0.3f, 16f * thick);
                link(from, to, k, rgb, alpha, 7f * thick);
                link(from, to, k, 0xFFFFFF, alpha, 2f * thick);
            } else if (style == 6) {
                link(from, to, k, rgb, alpha * 0.5f, 8f * thick);
                link(from, to, k, 0xFFFFFF, alpha, 2f * thick);
            } else {
                link(from, to, k, rgb, alpha * 0.9f, 5f * thick);
            }
        }
        // Перекладины «ДНК».
        if (style == 5 && step % 3 == 0) {
            Lines.line(to[0], to[1], to[2], to[3], to[4], to[5], rgb, alpha * 0.5f, 2f * thick);
        }
    }

    /** Отрезок нити k от прошлого шага к текущему. */
    private static void link(double[] from, double[] to, int k, int rgb, float alpha, float thick) {
        int i = k * 3;
        Lines.line(from[i], from[i + 1], from[i + 2], to[i], to[i + 1], to[i + 2], rgb, alpha, thick);
    }

    /** age: 0 у самой спины, 1 на конце хвоста. */
    static int colorAt(float age) {
        float flow = (float) (((age * 0.8 - anim * 0.5) % 1.0 + 1.0) % 1.0);
        float shimmer = (float) (0.85 + 0.15 * CircleLut.sin(age * 12 - anim * 8));
        return switch (color) {
            case 1 -> hsb(flow, 0.75f, 1f);
            case 2 -> hsb(hue / 360f, 0.8f, shimmer);
            case 3 -> mix(hsb(hue / 360f, 0.8f, 1f), hsb(hue2 / 360f, 0.8f, 1f), 1 - Math.abs(flow * 2 - 1));
            case 4 -> hsb(0.02f + 0.11f * (1 - Math.abs(flow * 2 - 1)), 0.95f, 1f);
            case 5 -> mix(0x58C8FF, 0xF2FFFF, 1 - Math.abs(flow * 2 - 1));
            case 6 -> mix(0xFF5E8A, 0xFFB347, 1 - Math.abs(flow * 2 - 1));
            default -> mix(ThemeEngine.primaryColor() & 0xFFFFFF, ThemeEngine.secondaryColor() & 0xFFFFFF,
                Math.max(0f, Math.min(1f, age + (shimmer - 0.85f) * 0.6f)));
        };
    }

    private static int hsb(float h, float s, float b) {
        return java.awt.Color.HSBtoRGB(h, s, b) & 0xFFFFFF;
    }

    private static int mix(int a, int b, float part) {
        int r = (int) (((a >> 16) & 255) * (1 - part) + ((b >> 16) & 255) * part);
        int g = (int) (((a >> 8) & 255) * (1 - part) + ((b >> 8) & 255) * part);
        int bl = (int) ((a & 255) * (1 - part) + (b & 255) * part);
        return r << 16 | g << 8 | bl;
    }
}
