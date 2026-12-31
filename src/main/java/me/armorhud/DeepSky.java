package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Глубокое небо. Для «Обычного» неба (preset 0) — старые слои туманности и звёзд в мире.
 * Для 12 процедурных небес — весь купол целиком: многослойный градиент, Млечный Путь,
 * туманности, сияние, солнце, вращающиеся мерцающие звёзды и чёрная дыра.
 * Никаких PNG: только вершины с цветами (POSITION_COLOR) через BufferBuilder.
 */
public class DeepSky {
    public static boolean enabled = true;
    public static final String[] NAMES = {"Космос", "Сакура", "Изумруд", "Закат"};
    public static int palette = 0;
    public static int power = 70; // %

    // ================= Старый DeepSky для обычного неба =================

    // верх неба, туманность 1, туманность 2
    private static final int[][] COLORS = {
        {0x1B1452, 0x7A3CFF, 0x1FB6FF}, {0x4A1650, 0xFF5FB0, 0xB58CFF},
        {0x06303A, 0x1FE0A0, 0x2A7BFF}, {0x3A1250, 0xFF6A3D, 0xFF3D8A}
    };

    public static void render(MinecraftClient client, float delta) {
        if (!enabled || Boost.level() == 3 || client.world.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        // Днём эффект почти прозрачный, после заката проявляется полностью.
        long day = client.world.getTimeOfDay() % 24_000;
        double night = Math.max(0, Math.min(1, Math.min(day - 11_500, 23_800 - day) / 1500.0));
        float strength = (float) ((0.22 + 0.78 * night) * power / 100.0);
        Vec3d center = client.player.getLerpedPos(delta).add(0, 1.6, 0);
        double t = System.currentTimeMillis() % 3_600_000 / 1000.0;
        int[] c = COLORS[palette];
        var camera = client.gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));

        gradient(center, c[0], strength);
        boolean lite = Polish.lite();

        // Туманность: облака из мягких кругов, медленно плывут.
        for (int i = 0; i < (lite ? 8 : 18); i++) {
            double az = Solid.noise(i / 3, 4) * Math.PI * 2 + Solid.noise(i, 5) * 0.55 + t * 0.004;
            double el = 0.35 + Solid.noise(i / 3, 6) * 0.6 + Solid.noise(i, 7) * 0.2;
            Vec3d p = dome(center, az, el, 88);
            double size = 8 + 10 * Solid.noise(i, 8);
            int rgb = i % 2 == 0 ? c[1] : c[2];
            int alpha = (int) (11 * strength * (0.8 + 0.2 * Math.sin(t * 0.4 + i)));
            for (int layer = 3; layer >= 1; layer--) {
                TargetMarker.dot(p, right, up, size * layer / 3.0, alpha << 24 | rgb);
            }
        }

        // Звёзды: дальние мелкие и много, ближние крупные и мерцают.
        int[] count = lite ? LITE_COUNT : FULL_COUNT;
        for (int layer = 0; layer < 3; layer++) {
            for (int i = 0; i < count[layer]; i++) {
                int id = i + layer * 1000;
                int k = layer * STARS + i;
                double az = STAR_AZ[k] + t * 0.002 * (layer + 1);
                double twinkle = 0.55 + 0.45 * Math.sin(t * STAR_SPEED[k] + id);
                double flat = STAR_COS[k] * RADIUS[layer];
                Vec3d p = center.add(Math.cos(az) * flat, STAR_SIN[k] * RADIUS[layer], Math.sin(az) * flat);
                int rgb = Solid.mix(0xFFFFFF, i % 2 == 0 ? c[1] : c[2], STAR_TINT[k]);
                int alpha = (int) (255 * night * twinkle * power / 100.0);
                TargetMarker.dot(p, right, up, SIZE[layer], alpha << 24 | rgb);
                if (layer == 2) {
                    TargetMarker.dot(p, right, up, SIZE[layer] * 3.2, (alpha / 7) << 24 | rgb);
                    Lines.line(p.add(right.multiply(-1.1 * twinkle)), p.add(right.multiply(1.1 * twinkle)),
                        rgb, alpha / 500f, 1.5f);
                    Lines.line(p.add(up.multiply(-1.1 * twinkle)), p.add(up.multiply(1.1 * twinkle)),
                        rgb, alpha / 500f, 1.5f);
                }
            }
        }

        // Падающая звезда раз в несколько секунд.
        if (night > 0.3) {
            int shot = (int) (t / 4.5);
            double life = (t % 4.5) / 0.9;
            if (life < 1) {
                double az = Solid.noise(shot, 11) * Math.PI * 2;
                double el = 0.6 + Solid.noise(shot, 12) * 0.5;
                for (int i = 0; i < 12; i++) {
                    double p = life - i * 0.022, q = p - 0.022;
                    if (q > 0) {
                        Lines.line(dome(center, az + p * 0.55, el - p * 0.3, 74),
                            dome(center, az + q * 0.55, el - q * 0.3, 74),
                            Solid.mix(0xFFFFFF, c[2], i / 11.0),
                            (float) ((1 - i / 12.0) * Math.sin(Math.PI * life) * night), 4f);
                    }
                }
            }
        }
    }

    private static Vec3d dome(Vec3d center, double az, double el, double radius) {
        return center.add(Math.cos(az) * Math.cos(el) * radius, Math.sin(el) * radius,
            Math.sin(az) * Math.cos(el) * radius);
    }

    /** Плавный переход: у горизонта прозрачно, к зениту насыщенный цвет. */
    private static void gradient(Vec3d center, int rgb, float strength) {
        for (int r = 0; r < RINGS; r++) {
            float alpha = (float) (0.55 * strength * RING_ALPHA[r]);
            for (int s = 0; s < SIDES; s++) {
                Solid.quad(center.add(DOME[r][s]), center.add(DOME[r][s + 1]),
                    center.add(DOME[r + 1][s + 1]), center.add(DOME[r + 1][s]), rgb, alpha / 2);
            }
        }
    }

    private static final int STARS = 170, RINGS = 10, SIDES = 24;
    private static final int[] FULL_COUNT = {170, 60, 14}, LITE_COUNT = {60, 25, 6};
    private static final double[] RADIUS = {95, 80, 66}, SIZE = {0.13, 0.2, 0.3};
    private static final double[] STAR_AZ = new double[STARS * 3], STAR_COS = new double[STARS * 3],
        STAR_SIN = new double[STARS * 3], STAR_SPEED = new double[STARS * 3], STAR_TINT = new double[STARS * 3];
    private static final double[] RING_ALPHA = new double[RINGS];
    private static final Vec3d[][] DOME = new Vec3d[RINGS + 1][SIDES + 1];

    static {
        for (int layer = 0; layer < 3; layer++) {
            for (int i = 0; i < STARS; i++) {
                int id = i + layer * 1000, k = layer * STARS + i;
                double el = Math.asin(0.12 + 0.88 * Solid.noise(id, 2));
                STAR_AZ[k] = Solid.noise(id, 1) * Math.PI * 2;
                STAR_COS[k] = Math.cos(el);
                STAR_SIN[k] = Math.sin(el);
                STAR_SPEED[k] = 1 + 3 * Solid.noise(id, 3);
                STAR_TINT[k] = Solid.noise(id, 9) * 0.6;
            }
        }
        for (int r = 0; r <= RINGS; r++) {
            double el = 0.12 + (Math.PI / 2 - 0.12) * r / RINGS;
            for (int s = 0; s <= SIDES; s++) {
                double a = Math.PI * 2 * s / SIDES;
                DOME[r][s] = dome(Vec3d.ZERO, a, el, 100);
            }
        }
        for (int r = 0; r < RINGS; r++) {
            RING_ALPHA[r] = Math.pow((r + 0.5) / RINGS, 0.8);
        }
    }

    // ================= Процедурный купол для 12 пресетов Sky =================

    private static final double TAU = Math.PI * 2.0;
    private static final float R_DOME = 100f, R_BAND = 99.2f, R_NEB = 98.4f, R_AUR = 98.8f,
        R_SUN = 98.9f, R_STAR = 98.2f, R_HOLE = 99.0f;

    // Высоты колец купола в долях от зенита (1 — зенит, 0 — горизонт, <0 — ниже горизонта):
    // зенит → верх → середина → горизонт → нижняя дымка.
    private static final float[] DOME_U = {1f, .88f, .74f, .58f, .42f, .27f, .13f, 0f, -.06f, -.13f, -.26f, -.45f, -.70f, -1f};
    private static final double[] DOME_Y = new double[DOME_U.length];
    private static final double[] DOME_COS = new double[DOME_U.length];
    private static final int[] RING_RGB = new int[DOME_U.length];
    private static final int DOME_AZ = 36;
    private static final double[] AZ_SIN = new double[DOME_AZ + 1], AZ_COS = new double[DOME_AZ + 1];

    // Млечный Путь: базис плоскости band (u, v) и нормаль n.
    private static final double[] BAND_U = new double[3], BAND_V = new double[3], BAND_N = new double[3];
    // полуширина (рад), альфа, акцент A, акцент B, смесь акцентов, доля белого, частота прожилок, фаза.
    private static final float[][] BAND_LAYERS = {
        {.24f, .085f, 0, 2, .35f, .00f, 3.1f, 0.4f},
        {.17f, .105f, 0, 1, .55f, .08f, 4.3f, 1.7f},
        {.11f, .115f, 1, 0, .60f, .22f, 5.7f, 3.1f},
        {.060f, .105f, 1, 2, .25f, .45f, 6.9f, 4.4f},
        {.026f, .110f, 1, 1, .00f, .70f, 8.3f, 5.6f},
    };
    private static final int BAND_SEG = 72;

    // Звёзды: три слоя + дополнительные звёзды вдоль Млечного Пути.
    private static final int SKY_STARS = 260, STAR_BAND = 150;
    private static final int[] STAR_FULL = {260, 90, 26}, STAR_LITE = {110, 40, 12}, BAND_STARS = {150, 70};
    private static final float[] STAR_SIZE = {0.42f, 0.68f, 1.05f};
    private static final double STAR_TILT = 0.41;
    private static final double[] ST_DX = new double[SKY_STARS * 3 + STAR_BAND];
    private static final double[] ST_DY = new double[SKY_STARS * 3 + STAR_BAND];
    private static final double[] ST_DZ = new double[SKY_STARS * 3 + STAR_BAND];
    private static final double[] ST_SPEED = new double[SKY_STARS * 3 + STAR_BAND];
    private static final double[] ST_PHASE = new double[SKY_STARS * 3 + STAR_BAND];
    private static final double[] ST_TINT = new double[SKY_STARS * 3 + STAR_BAND];
    private static final double[] ST_BRIGHT = new double[SKY_STARS * 3 + STAR_BAND];

    // Сияние: несколько волнистых занавесей.
    private static final int AUR_SEG = 40;
    private static final double[] AUR_AZ0 = {-2.15, -1.25, -.40, .45, 1.30, 2.05};
    private static final double[] AUR_SPAN = {1.05, 1.15, 1.25, 1.2, 1.15, 1.0};
    private static final double[] AUR_EL = {.22, .17, .25, .19, .23, .20};
    private static final double[] AUR_H = {.52, .46, .58, .5, .55, .48};
    private static final double[] AUR_R = {98.8, 98.4, 98.6, 98.2, 98.7, 98.5};

    // Чёрная дыра.
    private static final int HOLE_SEG = 56;
    private static final double HOLE_AZ = 0.55, HOLE_EL = 0.72, HOLE_R0 = 0.30;
    private static final double[] HOLE_COS = new double[HOLE_SEG + 1], HOLE_SIN = new double[HOLE_SEG + 1];

    // Кадровое состояние (без allocations в рендере).
    private static final int[] STOPS = new int[5], ACCS = new int[3];
    private static int WHITE = 0xFFFFFF, feature;
    private static float starPower, nebPower, timeSec, starAngle, horizonShift;
    private static boolean lite;
    private static final double[] TAN = new double[3], BIT = new double[3];
    private static final double[] PATCH_W = {.08, .55, .08, .55, 1.0, .55, .08, .55, .08};
    private static final int[] PATCH_ORDER = {0, 1, 4, 3, 1, 2, 5, 4, 3, 4, 7, 6, 4, 5, 8, 7};
    private static final double[] PVX = new double[9], PVY = new double[9], PVZ = new double[9];

    static {
        for (int r = 0; r < DOME_U.length; r++) {
            double el = DOME_U[r] * Math.PI / 2.0;
            DOME_Y[r] = Math.sin(el);
            DOME_COS[r] = Math.cos(el);
        }
        for (int a = 0; a <= DOME_AZ; a++) {
            double az = a * TAU / DOME_AZ;
            AZ_SIN[a] = Math.sin(az);
            AZ_COS[a] = -Math.cos(az);
        }
        // Плоскость Млечного Пути: наклонная диагональная полоса через всё небо.
        double nx = .62, ny = .42, nz = -.66;
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= nl; ny /= nl; nz /= nl;
        BAND_N[0] = nx; BAND_N[1] = ny; BAND_N[2] = nz;
        double ux = nz, uz = -nx, ul = Math.sqrt(ux * ux + uz * uz);
        ux /= ul; uz /= ul;
        BAND_U[0] = ux; BAND_U[1] = 0; BAND_U[2] = uz;
        BAND_V[0] = ny * uz;
        BAND_V[1] = nz * ux - nx * uz;
        BAND_V[2] = -ny * ux;
        for (int layer = 0; layer < 3; layer++) {
            for (int i = 0; i < SKY_STARS; i++) {
                int id = i + layer * 170, k = layer * SKY_STARS + i;
                double az = Solid.noise(id, 1) * TAU;
                double el = Math.asin(0.03 + 0.97 * Solid.noise(id, 2));
                double ce = Math.cos(el);
                ST_DX[k] = Math.sin(az) * ce;
                ST_DY[k] = Math.sin(el);
                ST_DZ[k] = -Math.cos(az) * ce;
                ST_SPEED[k] = 0.7 + 2.8 * Solid.noise(id, 3);
                ST_PHASE[k] = Solid.noise(id, 4) * TAU;
                ST_TINT[k] = Solid.noise(id, 9);
                ST_BRIGHT[k] = 0.55 + 0.45 * Solid.noise(id, 8);
            }
        }
        for (int i = 0; i < STAR_BAND; i++) {
            int id = i + 5000, k = 3 * SKY_STARS + i;
            double t = Solid.noise(id, 21) * TAU;
            double lat = (Solid.noise(id, 22) - .5) * 0.46;
            double cx = BAND_U[0] * Math.cos(t) + BAND_V[0] * Math.sin(t);
            double cy = BAND_U[1] * Math.cos(t) + BAND_V[1] * Math.sin(t);
            double cz = BAND_U[2] * Math.cos(t) + BAND_V[2] * Math.sin(t);
            double sx = cy * nz - cz * ny, sy = cz * nx - cx * nz, sz = cx * ny - cy * nx;
            ST_DX[k] = cx * Math.cos(lat) + sx * Math.sin(lat);
            ST_DY[k] = cy * Math.cos(lat) + sy * Math.sin(lat);
            ST_DZ[k] = cz * Math.cos(lat) + sz * Math.sin(lat);
            ST_SPEED[k] = 0.9 + 3.0 * Solid.noise(id, 23);
            ST_PHASE[k] = Solid.noise(id, 24) * TAU;
            ST_TINT[k] = Solid.noise(id, 25);
            ST_BRIGHT[k] = 0.45 + 0.45 * Solid.noise(id, 26);
        }
        for (int i = 0; i <= HOLE_SEG; i++) {
            double a = i * TAU / HOLE_SEG;
            HOLE_COS[i] = Math.cos(a);
            HOLE_SIN[i] = Math.sin(a);
        }
    }

    /** Готовит палитру и параметры кадра для текущего пресета. */
    static void prepare(long nowMs, float starRotation, float breath) {
        timeSec = (nowMs % 3_600_000L) / 1000f;
        for (int i = 0; i < 5; i++) {
            STOPS[i] = dim(Sky.stopRGB(i), breath);
        }
        for (int i = 0; i < 3; i++) {
            ACCS[i] = dim(Sky.accentRGB(i), breath);
        }
        WHITE = dim(Sky.litRGB(0xFFFFFF), breath);
        int p = Sky.preset;
        feature = p > 0 && p < Sky.FEATURE.length ? Sky.FEATURE[p] : 0;
        starPower = Sky.stars * (p > 0 && p < Sky.STAR_GAIN.length ? Sky.STAR_GAIN[p] : 0f);
        float depthK = 0.7f + 0.3f * Sky.depth / 100f;
        nebPower = (p > 0 && p < Sky.NEBULA_GAIN.length ? Sky.NEBULA_GAIN[p] : 0f) * depthK;
        horizonShift = SunsetSky.horizon / 100f * 0.35f;
        starAngle = starRotation;
        lite = Polish.lite();
    }

    private static int dim(int rgb, float k) {
        if (k >= 1f) {
            return rgb;
        }
        int r = (int) (((rgb >> 16) & 255) * k), g = (int) (((rgb >> 8) & 255) * k), b = (int) ((rgb & 255) * k);
        return r << 16 | g << 8 | b;
    }

    /** Собирает всё небо в один буфер: базовый купол, затем полупрозрачные слои поверх. */
    static void buildSky(BufferBuilder b) {
        drawDome(b);
        if ((feature & Sky.F_MILKY_WAY) != 0) {
            drawBand(b);
        }
        if ((feature & Sky.F_AURORA) != 0) {
            drawAurora(b);
        }
        if ((feature & Sky.F_SUN) != 0) {
            drawSun(b);
        }
        drawNebula(b);
        drawStars(b);
        if ((feature & Sky.F_BLACK_HOLE) != 0) {
            drawBlackHole(b);
        }
    }

    private static void vert(BufferBuilder b, double x, double y, double z, int rgb, float a) {
        int al = a <= 0f ? 0 : a >= 1f ? 255 : (int) (a * 255f + .5f);
        b.vertex((float) x, (float) y, (float) z).texture(0f, 0f)
            .color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, al);
    }

    private static double ss(double t) {
        if (t <= 0) {
            return 0;
        }
        if (t >= 1) {
            return 1;
        }
        return t * t * (3 - 2 * t);
    }

    // ---------- Базовый купол: 5 слоёв градиента ----------

    private static void drawDome(BufferBuilder b) {
        int rings = DOME_U.length;
        for (int r = 0; r < rings; r++) {
            RING_RGB[r] = gradient(DOME_U[r] + horizonShift);
        }
        for (int r = 0; r < rings - 1; r++) {
            int c0 = RING_RGB[r], c1 = RING_RGB[r + 1];
            double y0 = DOME_Y[r] * R_DOME, y1 = DOME_Y[r + 1] * R_DOME;
            double k0 = DOME_COS[r] * R_DOME, k1 = DOME_COS[r + 1] * R_DOME;
            for (int a = 0; a < DOME_AZ; a++) {
                vert(b, AZ_SIN[a] * k0, y0, AZ_COS[a] * k0, c0, 1f);
                vert(b, AZ_SIN[a + 1] * k0, y0, AZ_COS[a + 1] * k0, c0, 1f);
                vert(b, AZ_SIN[a + 1] * k1, y1, AZ_COS[a + 1] * k1, c1, 1f);
                vert(b, AZ_SIN[a] * k1, y1, AZ_COS[a] * k1, c1, 1f);
            }
        }
    }

    /** Цвет купола на нормированной высоте u: 1 — зенит, 0 — горизонт, -0.13 — нижняя дымка. */
    private static int gradient(double u) {
        if (u >= .58) {
            return Solid.mix(STOPS[1], STOPS[0], ss((u - .58) / .42));
        }
        if (u >= .27) {
            return Solid.mix(STOPS[2], STOPS[1], ss((u - .27) / .31));
        }
        if (u >= 0) {
            return Solid.mix(STOPS[3], STOPS[2], ss(u / .27));
        }
        if (u >= -.13) {
            return Solid.mix(STOPS[4], STOPS[3], ss((u + .13) / .13));
        }
        int deep = Solid.mix(STOPS[4], 0x000000, .55);
        if (u >= -.55) {
            return Solid.mix(deep, STOPS[4], ss((u + .55) / .42));
        }
        return deep;
    }

    // ---------- Касательный базис и мягкие пятна ----------

    private static void basis(double dx, double dy, double dz) {
        double ux = dz, uz = -dx;
        double len = Math.sqrt(ux * ux + uz * uz);
        if (len < 1e-5) {
            ux = 1;
            uz = 0;
            len = 1;
        }
        ux /= len;
        uz /= len;
        TAN[0] = ux; TAN[1] = 0; TAN[2] = uz;
        BIT[0] = dy * uz;
        BIT[1] = dz * ux - dx * uz;
        BIT[2] = -dy * ux;
    }

    /** Мягкое пятно на сфере неба: сетка 3×3 в касательной плоскости, края тают в прозрачность. */
    private static void patch(BufferBuilder b, double dx, double dy, double dz, double radius,
            double angleX, double angleY, int rgb, float alpha) {
        double tx = Math.tan(Math.max(-1.35, Math.min(1.35, angleX)));
        double ty = Math.tan(Math.max(-1.35, Math.min(1.35, angleY)));
        for (int gy = -1, k = 0; gy <= 1; gy++) {
            for (int gx = -1; gx <= 1; gx++, k++) {
                double u = gx * tx, v = gy * ty;
                double nx = dx + TAN[0] * u + BIT[0] * v;
                double ny = dy + TAN[1] * u + BIT[1] * v;
                double nz = dz + TAN[2] * u + BIT[2] * v;
                double inv = radius / Math.sqrt(nx * nx + ny * ny + nz * nz);
                PVX[k] = nx * inv; PVY[k] = ny * inv; PVZ[k] = nz * inv;
            }
        }
        for (int c = 0; c < 36; c += 4) {
            for (int q = 0; q < 4; q++) {
                int k = PATCH_ORDER[c + q];
                vert(b, PVX[k], PVY[k], PVZ[k], rgb, alpha * (float) PATCH_W[k]);
            }
        }
    }

    // ---------- Млечный Путь ----------

    private static void drawBand(BufferBuilder b) {
        int layers = lite ? 3 : BAND_LAYERS.length;
        float gain = lite ? .85f : 1f;
        for (int l = 0; l < layers; l++) {
            float[] cfg = BAND_LAYERS[l];
            double w = cfg[0], cw = Math.cos(w), sw = Math.sin(w);
            int rgb = Solid.mix(Solid.mix(ACCS[(int) cfg[2]], ACCS[(int) cfg[3]], cfg[4]), WHITE, cfg[5]);
            double pcx = 0, pcy = 0, pcz = 0, plx = 0, ply = 0, plz = 0, prx = 0, pry = 0, prz = 0;
            float pa = 0;
            for (int i = 0; i <= BAND_SEG; i++) {
                double t = i * TAU / BAND_SEG;
                double ct = Math.cos(t), st = Math.sin(t);
                double cx = BAND_U[0] * ct + BAND_V[0] * st;
                double cy = BAND_U[1] * ct + BAND_V[1] * st;
                double cz = BAND_U[2] * ct + BAND_V[2] * st;
                double sx = cy * BAND_N[2] - cz * BAND_N[1];
                double sy = cz * BAND_N[0] - cx * BAND_N[2];
                double sz = cx * BAND_N[1] - cy * BAND_N[0];
                double lx = cx * cw - sx * sw, ly = cy * cw - sy * sw, lz = cz * cw - sz * sw;
                double rx = cx * cw + sx * sw, ry = cy * cw + sy * sw, rz = cz * cw + sz * sw;
                double env = .55 + .30 * Math.sin(t * 3 + timeSec * .05 + l) + .15 * Math.sin(t * 7 - timeSec * .03 + l * 2.3);
                double lane = .5 + .5 * Math.sin(t * cfg[6] + cfg[7] + timeSec * .02);
                double mod = env * (.55 + .45 * lane);
                float a = (float) (cfg[1] * Math.max(.12, Math.min(1.25, mod))) * gain;
                if (i > 0 && (cy > -w - .04 || pcy > -w - .04)) {
                    // край → центр
                    vert(b, plx * R_BAND, ply * R_BAND, plz * R_BAND, rgb, 0f);
                    vert(b, pcx * R_BAND, pcy * R_BAND, pcz * R_BAND, rgb, pa);
                    vert(b, cx * R_BAND, cy * R_BAND, cz * R_BAND, rgb, a);
                    vert(b, lx * R_BAND, ly * R_BAND, lz * R_BAND, rgb, 0f);
                    // центр → край
                    vert(b, pcx * R_BAND, pcy * R_BAND, pcz * R_BAND, rgb, pa);
                    vert(b, prx * R_BAND, pry * R_BAND, prz * R_BAND, rgb, 0f);
                    vert(b, rx * R_BAND, ry * R_BAND, rz * R_BAND, rgb, 0f);
                    vert(b, cx * R_BAND, cy * R_BAND, cz * R_BAND, rgb, a);
                }
                pcx = cx; pcy = cy; pcz = cz;
                plx = lx; ply = ly; plz = lz;
                prx = rx; pry = ry; prz = rz;
                pa = a;
            }
        }
    }

    // ---------- Туманности ----------

    private static void drawNebula(BufferBuilder b) {
        if (nebPower <= .01f || (feature & Sky.F_NEBULA) == 0) {
            return;
        }
        int count = lite ? 14 : 30;
        for (int i = 0; i < count; i++) {
            double az = Solid.noise(i, 11) * TAU + timeSec * (.004 + .006 * Solid.noise(i, 15));
            double el = .07 + Solid.noise(i, 12) * 1.3;
            if (el > 1.45) {
                el = 1.45;
            }
            double ce = Math.cos(el);
            double dx = Math.sin(az) * ce, dy = Math.sin(el), dz = -Math.cos(az) * ce;
            double theta = .13 + .21 * Solid.noise(i, 13);
            float pulse = (float) (.82 + .18 * Math.sin(timeSec * .35 + i * 1.7));
            float alpha = nebPower * (.20f + .13f * (float) Solid.noise(i, 14)) * pulse;
            int pick = i % 3;
            int rgb = (i & 3) == 3 ? Solid.mix(ACCS[0], STOPS[1], .45) : ACCS[pick];
            basis(dx, dy, dz);
            patch(b, dx, dy, dz, R_NEB, theta, theta * .78, rgb, alpha);
            if (!lite) {
                double ox = (Solid.noise(i, 16) - .5) * .9, oy = (Solid.noise(i, 17) - .5) * .9;
                double nx = dx + TAN[0] * ox * theta + BIT[0] * oy * theta;
                double ny = dy + TAN[1] * ox * theta + BIT[1] * oy * theta;
                double nz = dz + TAN[2] * ox * theta + BIT[2] * oy * theta;
                double inv = 1.0 / Math.sqrt(nx * nx + ny * ny + nz * nz);
                nx *= inv; ny *= inv; nz *= inv;
                basis(nx, ny, nz);
                double theta2 = theta * (.52 + .28 * Solid.noise(i, 18));
                patch(b, nx, ny, nz, R_NEB, theta2, theta2 * .8, ACCS[(pick + 1) % 3], alpha * .62f);
            }
        }
    }

    // ---------- Северное сияние ----------

    private static void drawAurora(BufferBuilder b) {
        int colBottom = Solid.mix(ACCS[0], ACCS[1], .25);
        int colMid = Solid.mix(ACCS[0], ACCS[1], .72);
        int colTop = ACCS[2];
        int curtains = lite ? 3 : AUR_AZ0.length;
        for (int ci = 0; ci < curtains; ci++) {
            int k = lite ? ci * 2 : ci;
            double az0 = AUR_AZ0[k], span = AUR_SPAN[k], baseEl = AUR_EL[k] + horizonShift * .5,
                hBase = AUR_H[k], radius = AUR_R[k];
            double pBx = 0, pBy = 0, pBz = 0, pMx = 0, pMy = 0, pMz = 0, pTx = 0, pTy = 0, pTz = 0;
            float pBa = 0, pMa = 0;
            for (int i = 0; i <= AUR_SEG; i++) {
                double s = i / (double) AUR_SEG;
                double az = az0 + span * s;
                double bot = baseEl + .055 * Math.sin(s * 6.3 + timeSec * .55 + k * 1.9)
                    + .028 * Math.sin(s * 13.0 - timeSec * .9 + k * .7);
                double h = hBase + .10 * Math.sin(s * 4.2 + k * 1.3 + timeSec * .3);
                double mid = bot + h * .45, top = bot + h;
                double se = Math.sin(az), ce = Math.cos(az);
                double cb = Math.cos(bot), sb = Math.sin(bot);
                double cm = Math.cos(mid), sm = Math.sin(mid);
                double ct = Math.cos(top), st = Math.sin(top);
                double bx = se * cb * radius, by = sb * radius, bz = -ce * cb * radius;
                double mx = se * cm * radius, my = sm * radius, mz = -ce * cm * radius;
                double tx = se * ct * radius, ty = st * radius, tz = -ce * ct * radius;
                double fade = ss(s / .10) * ss((1 - s) / .10);
                double wave = .5 + .5 * Math.sin(s * 8.5 + timeSec * .8 + k * 2.3);
                double streak = .74 + .26 * Math.sin(s * 41.0 + k * 2.1 + timeSec * 1.6);
                float inten = (float) (fade * (.30 + .70 * wave) * streak);
                float ba = .78f * inten, ma = .42f * inten;
                if (i > 0) {
                    vert(b, pBx, pBy, pBz, colBottom, pBa);
                    vert(b, bx, by, bz, colBottom, ba);
                    vert(b, mx, my, mz, colMid, ma);
                    vert(b, pMx, pMy, pMz, colMid, pMa);

                    vert(b, pMx, pMy, pMz, colMid, pMa);
                    vert(b, mx, my, mz, colMid, ma);
                    vert(b, tx, ty, tz, colTop, 0f);
                    vert(b, pTx, pTy, pTz, colTop, 0f);
                }
                pBx = bx; pBy = by; pBz = bz;
                pMx = mx; pMy = my; pMz = mz;
                pTx = tx; pTy = ty; pTz = tz;
                pBa = ba; pMa = ma;
            }
        }
    }

    // ---------- Солнце и его ореол ----------

    private static void drawSun(BufferBuilder b) {
        boolean day = Sky.preset == 11;
        double az = day ? .55 : -.45;
        double el = (day ? .74 : .09) + (day ? 0 : horizonShift * .5);
        double ce = Math.cos(el);
        double dx = Math.sin(az) * ce, dy = Math.sin(el), dz = -Math.cos(az) * ce;
        basis(dx, dy, dz);
        double pulse = 1 + .035 * Math.sin(timeSec * .7);
        int warm = day ? Solid.mix(ACCS[0], WHITE, .6) : ACCS[0];
        int core = day ? WHITE : Solid.mix(ACCS[0], WHITE, .75);
        if (day) {
            patch(b, dx, dy, dz, R_SUN, .62 * pulse, .62 * pulse, ACCS[2], .34f);
            patch(b, dx, dy, dz, R_SUN, .27 * pulse, .27 * pulse, warm, .55f);
            patch(b, dx, dy, dz, R_SUN, .105 * pulse, .105 * pulse, core, .95f);
            patch(b, dx, dy, dz, R_SUN, .042 * pulse, .042 * pulse, WHITE, 1f);
        } else {
            patch(b, dx, dy, dz, R_SUN, .85 * pulse, .34 * pulse, ACCS[0], .40f);
            patch(b, dx, dy, dz, R_SUN, .45 * pulse, .24 * pulse, warm, .55f);
            patch(b, dx, dy, dz, R_SUN, .17 * pulse, .14 * pulse, core, .92f);
            patch(b, dx, dy, dz, R_SUN, .085 * pulse, .075 * pulse, WHITE, .98f);
        }
    }

    // ---------- Звёзды: вращение купола и мерцание ----------

    private static void drawStars(BufferBuilder b) {
        if (starPower <= .01f) {
            return;
        }
        double ca = Math.cos(starAngle), sa = Math.sin(starAngle);
        double ct = Math.cos(STAR_TILT), st = Math.sin(STAR_TILT);
        int[] counts = lite ? STAR_LITE : STAR_FULL;
        for (int layer = 0; layer < 3; layer++) {
            int count = counts[layer];
            for (int i = 0; i < count; i++) {
                star(b, layer * SKY_STARS + i, layer, ca, sa, ct, st);
            }
            if (layer == 0 && (feature & Sky.F_MILKY_WAY) != 0) {
                int bandCount = lite ? BAND_STARS[1] : BAND_STARS[0];
                for (int i = 0; i < bandCount; i++) {
                    star(b, 3 * SKY_STARS + i, 0, ca, sa, ct, st);
                }
            }
        }
    }

    private static void star(BufferBuilder b, int k, int layer, double ca, double sa, double ct, double st) {
        double x = ST_DX[k], y = ST_DY[k], z = ST_DZ[k];
        // Вращение вокруг оси мира (Y), затем наклон оси вращения.
        double x1 = x * ca + z * sa;
        double z1 = -x * sa + z * ca;
        double dx = x1 * ct - y * st;
        double dy = x1 * st + y * ct;
        double dz = z1;
        if (dy <= .01) {
            return;
        }
        float fade = (float) ss(dy / .16);
        if (fade <= .01f) {
            return;
        }
        double tw = .45 + .55 * (.5 + .5 * Math.sin(timeSec * ST_SPEED[k] + ST_PHASE[k]));
        float alpha = (float) (starPower * ST_BRIGHT[k] * tw * fade);
        if (alpha < .02f) {
            return;
        }
        if (alpha > 1f) {
            alpha = 1f;
        }
        double tint = ST_TINT[k];
        int rgb = Solid.mix(Solid.mix(WHITE, ACCS[layer % 3], tint * .75), ACCS[(layer + 1) % 3], tint * .25);
        basis(dx, dy, dz);
        double px = dx * R_STAR, py = dy * R_STAR, pz = dz * R_STAR;
        double s = STAR_SIZE[layer] * (.72 + .55 * ST_BRIGHT[k]);
        double ux = TAN[0] * s, uy = TAN[1] * s, uz = TAN[2] * s;
        double vx = BIT[0] * s, vy = BIT[1] * s, vz = BIT[2] * s;
        // Яркое ядро звезды.
        vert(b, px - ux - vx, py - uy - vy, pz - uz - vz, rgb, alpha);
        vert(b, px + ux - vx, py + uy - vy, pz + uz - vz, rgb, alpha);
        vert(b, px + ux + vx, py + uy + vy, pz + uz + vz, rgb, alpha);
        vert(b, px - ux + vx, py - uy + vy, pz - uz + vz, rgb, alpha);
        // Мягкий ореол.
        double halo = s * 3.2 / R_STAR;
        patch(b, dx, dy, dz, R_STAR, halo, halo, rgb, alpha * .34f);
    }

    // ---------- Чёрная дыра: чёрный горизонт и золотое кольцо с фиолетовым ореолом ----------

    private static void drawBlackHole(BufferBuilder b) {
        double ce = Math.cos(HOLE_EL);
        double cx = Math.sin(HOLE_AZ) * ce, cy = Math.sin(HOLE_EL), cz = -Math.cos(HOLE_AZ) * ce;
        basis(cx, cy, cz);
        double e1x = TAN[0], e1y = TAN[1], e1z = TAN[2];
        double e2x = BIT[0], e2y = BIT[1], e2z = BIT[2];
        // Горизонт событий: чёрный диск поверх звёзд.
        double rH = HOLE_R0 * .982;
        double cr = Math.cos(rH), sr = Math.sin(rH);
        double ccx = cx * R_HOLE, ccy = cy * R_HOLE, ccz = cz * R_HOLE;
        for (int i = 0; i < HOLE_SEG; i++) {
            int j = (i + 1) % HOLE_SEG;
            double ax = (cx * cr + sr * (HOLE_COS[i] * e1x + HOLE_SIN[i] * e2x)) * R_HOLE;
            double ay = (cy * cr + sr * (HOLE_COS[i] * e1y + HOLE_SIN[i] * e2y)) * R_HOLE;
            double az = (cz * cr + sr * (HOLE_COS[i] * e1z + HOLE_SIN[i] * e2z)) * R_HOLE;
            double bx = (cx * cr + sr * (HOLE_COS[j] * e1x + HOLE_SIN[j] * e2x)) * R_HOLE;
            double by = (cy * cr + sr * (HOLE_COS[j] * e1y + HOLE_SIN[j] * e2y)) * R_HOLE;
            double bz = (cz * cr + sr * (HOLE_COS[j] * e1z + HOLE_SIN[j] * e2z)) * R_HOLE;
            vert(b, ccx, ccy, ccz, 0, 1f);
            vert(b, ax, ay, az, 0, 1f);
            vert(b, bx, by, bz, 0, 1f);
            vert(b, ccx, ccy, ccz, 0, 1f);
        }
        int goldW = Solid.mix(ACCS[1], WHITE, .55);
        int gold = ACCS[0];
        int violet = ACCS[2];
        int violetFar = Solid.mix(ACCS[2], STOPS[2], .5);
        holeBand(b, cx, cy, cz, e1x, e1y, e1z, e2x, e2y, e2z, .955, .995, violet, violet, .55f, .95f, .25f, 2, .3);
        holeBand(b, cx, cy, cz, e1x, e1y, e1z, e2x, e2y, e2z, .985, 1.065, goldW, gold, .98f, .55f, .30f, 3, 1.1);
        holeBand(b, cx, cy, cz, e1x, e1y, e1z, e2x, e2y, e2z, 1.04, 1.38, gold, gold, .42f, 0f, .35f, 2, 2.0);
        holeBand(b, cx, cy, cz, e1x, e1y, e1z, e2x, e2y, e2z, 1.30, 2.10, violet, violetFar, .26f, 0f, .30f, 2, .7);
        holeBand(b, cx, cy, cz, e1x, e1y, e1z, e2x, e2y, e2z, 1.85, 2.70, violetFar, violetFar, .11f, 0f, 0f, 1, 0);
    }

    private static void holeBand(BufferBuilder b, double cx, double cy, double cz,
            double e1x, double e1y, double e1z, double e2x, double e2y, double e2z,
            double rIn, double rOut, int rgbIn, int rgbOut, float aIn, float aOut,
            float modAmp, double modFreq, double modPhase) {
        double ci = Math.cos(rIn * HOLE_R0), si = Math.sin(rIn * HOLE_R0);
        double co = Math.cos(rOut * HOLE_R0), so = Math.sin(rOut * HOLE_R0);
        double flowT = timeSec * .9 + modPhase;
        for (int i = 0; i < HOLE_SEG; i++) {
            int j = (i + 1) % HOLE_SEG;
            double u0x = HOLE_COS[i] * e1x + HOLE_SIN[i] * e2x;
            double u0y = HOLE_COS[i] * e1y + HOLE_SIN[i] * e2y;
            double u0z = HOLE_COS[i] * e1z + HOLE_SIN[i] * e2z;
            double u1x = HOLE_COS[j] * e1x + HOLE_SIN[j] * e2x;
            double u1y = HOLE_COS[j] * e1y + HOLE_SIN[j] * e2y;
            double u1z = HOLE_COS[j] * e1z + HOLE_SIN[j] * e2z;
            double m0 = 1 - modAmp + modAmp * (.5 + .5 * Math.sin(i * TAU / HOLE_SEG * modFreq + flowT));
            double m1 = 1 - modAmp + modAmp * (.5 + .5 * Math.sin(j * TAU / HOLE_SEG * modFreq + flowT));
            float ai0 = (float) (aIn * m0), ao0 = (float) (aOut * m0);
            float ai1 = (float) (aIn * m1), ao1 = (float) (aOut * m1);
            vert(b, (cx * ci + si * u0x) * R_HOLE, (cy * ci + si * u0y) * R_HOLE, (cz * ci + si * u0z) * R_HOLE, rgbIn, ai0);
            vert(b, (cx * co + so * u0x) * R_HOLE, (cy * co + so * u0y) * R_HOLE, (cz * co + so * u0z) * R_HOLE, rgbOut, ao0);
            vert(b, (cx * co + so * u1x) * R_HOLE, (cy * co + so * u1y) * R_HOLE, (cz * co + so * u1z) * R_HOLE, rgbOut, ao1);
            vert(b, (cx * ci + si * u1x) * R_HOLE, (cy * ci + si * u1y) * R_HOLE, (cz * ci + si * u1z) * R_HOLE, rgbIn, ai1);
        }
    }
}
