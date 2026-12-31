package me.armorhud;

/**
 * 12 процедурных небес + обычное. У каждого пресета пять слоёв палитры
 * (зенит → верх → середина → горизонт → нижняя дымка) и два набора цветов A/B,
 * между которыми небо плавно переливается. Глубина/насыщенность и яркость
 * применяются к цветам до отрисовки, поэтому туман и небо всегда совпадают.
 */
public final class Sky {
    private Sky() {
    }

    public static final String[] NAMES = {
        "Обычное",
        "Галактика Андромеды",
        "Космическая туманность",
        "Чёрная дыра",
        "Полночный обсидиан",
        "Аметистовая бездна",
        "Кровавое затмение",
        "Северное сияние",
        "Розовый закат",
        "Киберпанк неон",
        "Арктический лёд",
        "Лазурный день",
        "Свой градиент"
    };
    /** Номер пресета «Свой градиент». */
    public static final int CUSTOM = 12;

    /** Особенности пресетов для DeepSky. */
    public static final int F_MILKY_WAY = 1, F_NEBULA = 2, F_BLACK_HOLE = 4, F_AURORA = 8, F_SUN = 16;

    // Порядок цветов: зенит, верх, середина, горизонт, нижняя дымка.
    static final int[][] PAL_A = {
        {0, 0, 0, 0, 0},                                                     // Обычное
        {0x02030B, 0x060A1E, 0x0C1536, 0x162A5C, 0x0A1430},                 // Галактика Андромеды
        {0x05030F, 0x100A2E, 0x1F1150, 0x2C1C6E, 0x150B40},                 // Космическая туманность
        {0x010102, 0x030307, 0x05050C, 0x0A0714, 0x05040A},                 // Чёрная дыра
        {0x05060E, 0x0B0E1C, 0x13172A, 0x2C334C, 0x151A2C},                 // Полночный обсидиан
        {0x0C041E, 0x1C0940, 0x38126A, 0x6C2CAC, 0x2A0F54},                 // Аметистовая бездна
        {0x0A0206, 0x1C050C, 0x3A0A14, 0x8E1622, 0x3C0A12},                 // Кровавое затмение
        {0x020610, 0x05101E, 0x0A1B32, 0x12304A, 0x081826},                 // Северное сияние
        {0x1B1B5E, 0x4A2E86, 0xC44A8C, 0xFFB35C, 0xE0786A},                 // Розовый закат
        {0x04062A, 0x0A1052, 0x141E86, 0xFF2E9A, 0x5C1E8C},                 // Киберпанк неон
        {0x041028, 0x0A2050, 0x143C82, 0x6FE0F2, 0x2A6A9E},                 // Арктический лёд
        {0x0F4FB8, 0x1E6AD8, 0x3E94F0, 0x9AD8FF, 0x7CC0F0},                 // Лазурный день
        {0, 0, 0, 0, 0}                                                      // Свой градиент
    };
    static final int[][] PAL_B = {
        {0, 0, 0, 0, 0},
        {0x030612, 0x0A1236, 0x142258, 0x24427E, 0x12224A},
        {0x040C14, 0x0A1E36, 0x14405C, 0x1E4484, 0x0C2244},
        {0x020104, 0x06030C, 0x0C0618, 0x160C26, 0x0A0514},
        {0x070A14, 0x10162A, 0x1A233C, 0x3E4866, 0x1C2440},
        {0x130530, 0x280D58, 0x4C1C8E, 0x8C46CE, 0x39146E},
        {0x120308, 0x2A0812, 0x52101E, 0xC62430, 0x56101A},
        {0x030A14, 0x081A28, 0x0E2A40, 0x1A3E5C, 0x0C2030},
        {0x241B6E, 0x5C3A96, 0xE0609A, 0xFFD07A, 0xF08C7A},
        {0x060838, 0x0E1868, 0x1C2AA8, 0xFF5CC4, 0x7A2AB0},
        {0x061838, 0x0E2C68, 0x1C4EA0, 0xA0F0FF, 0x3A80B8},
        {0x1860CC, 0x2A7EEA, 0x50AAFA, 0xBCE8FF, 0x92D0FF},
        {0, 0, 0, 0, 0}
    };
    // Акценты: 0 — основной свет, 1 — яркое ядро, 2 — дальний оттенок.
    static final int[][] ACC_A = {
        {0xFFFFFF, 0xFFFFFF, 0xFFFFFF},
        {0xA8C0FF, 0xD8C8FF, 0x6FA8FF},
        {0xB24BFF, 0x38E8E0, 0xFF6AD5},
        {0xFFB347, 0xFFE9A8, 0x9B5CFF},
        {0xD4DDF2, 0x93A2C8, 0xF0F4FF},
        {0xC89BFF, 0xE7C6FF, 0x8A5CFF},
        {0xFF5A3C, 0xFFB08A, 0xD42A40},
        {0x3CFFB0, 0x2BE8D8, 0x7CFFD8},
        {0xFF7AB8, 0xFFD27A, 0xA77BFF},
        {0xFF3FAE, 0x3FE8FF, 0x9D5CFF},
        {0x9FF4FF, 0xE0FBFF, 0x5CC8FF},
        {0xFFF6D8, 0xFFFFFF, 0xBFE8FF},
        {0xFFFFFF, 0xFFFFFF, 0xFFFFFF}
    };
    static final int[][] ACC_B = {
        {0xFFFFFF, 0xFFFFFF, 0xFFFFFF},
        {0xFFD0EA, 0xB8E4FF, 0x9A86FF},
        {0x5C8CFF, 0x4CFFC0, 0xC86AFF},
        {0xFF9A3C, 0xFFF2C8, 0xB07CFF},
        {0xE6ECFA, 0xAEBDE0, 0xC8D4F2},
        {0xE0B0FF, 0xFFC6F0, 0xA57CFF},
        {0xFF7A4A, 0xFFD0A0, 0xE84458},
        {0x5CFF9A, 0x38D8FF, 0x9B8CFF},
        {0xFF9AC8, 0xFFE6A0, 0xC49BFF},
        {0xFF6AC8, 0x6AF0FF, 0xB87CFF},
        {0xC8FAFF, 0xFFFFFF, 0x7CE0FF},
        {0xFFFBE8, 0xFFFFFF, 0xD8F4FF},
        {0xFFFFFF, 0xFFFFFF, 0xFFFFFF}
    };
    /** Насколько пресет показывает звёзды (0..1). */
    static final float[] STAR_GAIN = {0f, 1f, .78f, .42f, .7f, .7f, .55f, .88f, .05f, .5f, .45f, 0f, .22f};
    /** Сила туманностей и облаков (0..1). */
    static final float[] NEBULA_GAIN = {0f, .5f, 1f, .08f, .24f, .5f, .42f, .1f, .3f, .42f, .3f, .36f, 0f};
    /** Что ещё рисует DeepSky поверх градиента. */
    static final int[] FEATURE = {
        0,
        F_MILKY_WAY | F_NEBULA,
        F_NEBULA,
        F_BLACK_HOLE | F_NEBULA,
        F_NEBULA,
        F_NEBULA,
        F_NEBULA,
        F_AURORA,
        F_SUN | F_NEBULA,
        F_NEBULA,
        F_NEBULA,
        F_SUN | F_NEBULA,
        0
    };

    public static int preset = 1;
    public static float brightness = 1.0f, stars = 0.8f;
    /** «Плавный перелив цветов». */
    public static boolean smooth = true;
    /** Скорость перелива, 0.05..1.0. */
    public static float transitionSpeed = 0.18f;
    /** «Глубина / Насыщенность цвета», 0..100. */
    public static int depth = 60;
    /** Оттенки для пресета «Свой градиент»: верх, середина, горизонт. */
    public static int customTop = 248, customMid = 328, customHorizon = 34;
    // Старые поля конфига: оставлены, чтобы прежние настройки читались без ошибок.
    public static int hue = 0;
    public static int fogSync = 75;

    private static long lastNanos = System.nanoTime();
    private static float phase;
    private static int litMirror = -1;
    private static float brightMirror = -1f;

    public static void changePreset(int step) {
        preset = Math.floorMod(preset + step, NAMES.length);
    }

    public static void changeBrightness(float step) {
        setBrightness(brightness + step);
    }

    /** Ставит яркость и сразу обновляет зеркало для тумана и старых ползунков. */
    public static void setBrightness(float value) {
        brightness = clamp(value, .2f, 1f);
        SunsetSky.brightness = Math.max(20, Math.min(100, Math.round(brightness * 100f)));
        litMirror = SunsetSky.brightness;
        brightMirror = brightness;
    }

    public static void changeStars(float step) {
        stars = clamp(stars + step, 0f, 1f);
    }

    /** Каждый тик: перелив и синхронизация яркости с ползунком/клавишами. */
    public static void tick() {
        long now = System.nanoTime();
        float dt = Math.min((now - lastNanos) / 1_000_000_000f, .05f);
        lastNanos = now;
        if (smooth) {
            phase = (phase + dt * transitionSpeed * 0.15f) % 1f;
        }
        syncLight();
    }

    /** Ставит зеркало яркости SunsetSky.brightness по Sky.brightness (после загрузки конфига). */
    public static void syncLightNow() {
        setBrightness(brightness);
    }

    private static void syncLight() {
        if (SunsetSky.brightness != litMirror && brightMirror >= 0f && Math.abs(brightness - brightMirror) < 1e-4f) {
            // Яркость менялась клавишами напрямую в SunsetSky.brightness.
            brightness = clamp(SunsetSky.brightness / 100f, .2f, 1f);
        } else {
            SunsetSky.brightness = Math.max(20, Math.min(100, Math.round(brightness * 100f)));
        }
        litMirror = SunsetSky.brightness;
        brightMirror = brightness;
    }

    /** Фаза перелива 0..1: 0 — набор A, 1 — набор B. */
    public static float flow() {
        return smooth ? (float) (.5 - .5 * Math.cos(phase * Math.PI * 2.0)) : 0f;
    }

    /** Цвет слоя палитры (0 зенит .. 4 нижняя дымка) с учётом глубины, без яркости. */
    static int stopRaw(int i) {
        if (preset == 0 || i < 0 || i >= 5) {
            return 0;
        }
        float f = flow();
        int rgb;
        if (preset == CUSTOM) {
            rgb = blend(customColor(i, 0f), customColor(i, 24f), f);
        } else {
            rgb = blend(PAL_A[preset][i], PAL_B[preset][i], f);
        }
        return grade(rgb);
    }

    /** Акцентный цвет (0 основной, 1 ядро, 2 дальний) с учётом глубины, без яркости. */
    static int accentRaw(int i) {
        if (preset == 0 || i < 0 || i >= 3) {
            return 0xFFFFFF;
        }
        float f = flow();
        int rgb;
        if (preset == CUSTOM) {
            int base = i == 0 ? customMid : i == 1 ? customHorizon : customTop + 40;
            rgb = blend(hsv(base, .62f, .92f), hsv(base + 24f, .68f, .96f), f);
        } else {
            rgb = blend(ACC_A[preset][i], ACC_B[preset][i], f);
        }
        return grade(rgb);
    }

    /** Слой палитры с глубиной и яркостью, 0xRRGGBB. */
    public static int stopRGB(int i) {
        return lit(stopRaw(i));
    }

    /** Акцент с глубиной и яркостью, 0xRRGGBB. */
    public static int accentRGB(int i) {
        return lit(accentRaw(i));
    }

    /** Произвольный цвет, проведённый через глубину и яркость (0xRRGGBB). */
    public static int litRGB(int rgb) {
        return lit(grade(rgb));
    }

    /** Текущий цвет горизонта без яркости (её применяет туман и рендер). */
    public static int rawHorizon() {
        return 0xFF000000 | stopRaw(3);
    }

    public static int skyColor() {
        return 0xFF000000 | stopRGB(3);
    }

    public static int glowColor() {
        return 0xFF000000 | accentRGB(0);
    }

    private static int customColor(int index, float shift) {
        float top = customTop + shift, mid = customMid + shift, hor = customHorizon + shift;
        switch (index) {
            case 0:
                return hsv(top, .74f, .28f + (shift == 0f ? 0f : .05f));
            case 1:
                return hsv(top, .76f, .44f + (shift == 0f ? 0f : .05f));
            case 2:
                return hsv(mid, .64f, .80f);
            case 3:
                return hsv(hor, .55f, .98f);
            default:
                return hsv(hor + 8f, .50f, .74f);
        }
    }

    private static int lit(int rgb) {
        int r = Math.min(255, (int) (((rgb >> 16) & 255) * brightness));
        int g = Math.min(255, (int) (((rgb >> 8) & 255) * brightness));
        int b = Math.min(255, (int) ((rgb & 255) * brightness));
        return r << 16 | g << 8 | b;
    }

    /** Глубина/насыщенность: 0 — пастель, 50 — исходный цвет, 100 — глубокий и насыщенный. */
    private static int grade(int rgb) {
        float r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        float k = depth / 50f;
        float luma = .299f * r + .587f * g + .114f * b;
        r = luma + (r - luma) * k;
        g = luma + (g - luma) * k;
        b = luma + (b - luma) * k;
        double gamma = 1.0 + .22 * (depth - 50) / 50.0;
        r = 255f * (float) Math.pow(Math.max(0f, Math.min(1f, r / 255f)), gamma);
        g = 255f * (float) Math.pow(Math.max(0f, Math.min(1f, g / 255f)), gamma);
        b = 255f * (float) Math.pow(Math.max(0f, Math.min(1f, b / 255f)), gamma);
        return clamp255(r) << 16 | clamp255(g) << 8 | clamp255(b);
    }

    private static int hsv(float h, float s, float v) {
        h = ((h % 360f) + 360f) % 360f;
        float c = v * s, x = c * (1f - Math.abs((h / 60f) % 2f - 1f)), m = v - c;
        float r, g, b;
        if (h < 60f) {
            r = c; g = x; b = 0f;
        } else if (h < 120f) {
            r = x; g = c; b = 0f;
        } else if (h < 180f) {
            r = 0f; g = c; b = x;
        } else if (h < 240f) {
            r = 0f; g = x; b = c;
        } else if (h < 300f) {
            r = x; g = 0f; b = c;
        } else {
            r = c; g = 0f; b = x;
        }
        return clamp255((r + m) * 255f) << 16 | clamp255((g + m) * 255f) << 8 | clamp255((b + m) * 255f);
    }

    private static int clamp255(float v) {
        return v <= 0f ? 0 : v >= 255f ? 255 : (int) (v + .5f);
    }

    private static float clamp(float v, float a, float b) {
        return Math.max(a, Math.min(b, v));
    }

    private static int blend(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    /** Старый API: умножает цвет на яркость и добавляет непрозрачную альфу. */
    public static int shade(int rgb) {
        int r = Math.min(255, (int) (((rgb >> 16) & 255) * brightness));
        int g = Math.min(255, (int) (((rgb >> 8) & 255) * brightness));
        int b = Math.min(255, (int) ((rgb & 255) * brightness));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
