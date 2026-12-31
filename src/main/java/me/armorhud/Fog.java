package me.armorhud;

import org.joml.Vector4f;

/** Мягкий цветной туман и летающие пылинки. */
public class Fog {
    public static final String[] NAMES = {"Выкл", "Тёплая дымка", "Розовый", "Фиолетовый", "Голубой", "Белый", "Свой", "Переливы", "По времени"};
    private static final int[] COLORS = {0, 0xF2DFB4, 0xF2B6D0, 0xB79AF0, 0xAFD4F5, 0xE8ECEF};

    public static int preset = 1;
    public static int level = 5;       // плотность 1..10
    public static boolean dust = false;
    public static int hue = 210;        // цвет для пункта «Свой»
    public static int saturation = 25;  // проценты
    public static int value = 95;       // яркость своего цвета, проценты
    public static int start = 16;       // блоки: где туман начинается
    public static int end = 128;        // блоки: где он полностью плотный
    public static final String[] DUST_NAMES = {"Пепел", "Светлячки", "Сакура", "Снежинки", "Души"};
    public static int dustType = 0;
    public static int dustAmount = 3;  // густота: на единицу 16 пылинок
    public static int dustRadius = 12; // блоков

    public static boolean sync = false; // брать цвет у неба или темы

    private static float shownR, shownG, shownB;
    private static long tintAt;
    private static int wanted;
    private static long wantedAt;

    /** Цвет выбранного пункта; «Переливы» плавно гуляют от голубого к розовому. */
    private static int target() {
        long now = System.currentTimeMillis();
        if (sync) {
            if (SunsetSky.active()) {
                return SunsetSky.horizonColor() & 0xFFFFFF;
            }
            if (Sky.preset != 0) {
                return Sky.glowColor() & 0xFFFFFF;
            }
            return me.armorhud.core.ThemeEngine.primaryColor() & 0xFFFFFF;
        }
        if (preset < COLORS.length) {
            return COLORS[preset];
        }
        float h = hue / 360f;
        float s = saturation / 100f;
        float v = 0.95f;
        if (preset == COLORS.length) {
            v = value / 100f;
        }
        if (preset == COLORS.length + 1) {
            h = 0.72f + 0.17f * (float) Math.sin(now % 25_133 / 4000.0);
        } else if (preset == COLORS.length + 2) {
            var world = net.minecraft.client.MinecraftClient.getInstance().world;
            long time = world.getTimeOfDay() % 24_000;
            if (time < 2_000 || time >= 23_000) {
                return 0xF7C6A8; // рассвет
            }
            if (time < 11_000) {
                return 0xBFDDF5; // день
            }
            return time < 14_000 ? 0xF29A7A : 0x6C6FC4; // закат и ночь
        }
        return java.awt.Color.HSBtoRGB(h, s, v) & 0xFFFFFF;
    }

    /** Метка в альфе цвета: по ней fog.glsl включает плавную кривую и узнаёт плотность. */
    public static float marker() {
        return 0.999f + Math.max(1, Math.min(10, level)) * 0.00005f;
    }

    /** Смешивает цвет тумана игры с выбранным. Ночью туман остаётся тёмным. */
    public static void tint(Vector4f color) {
        float light = Math.max(0.15f, Math.min(1f, Math.max(color.x, Math.max(color.y, color.z))));
        long now = System.currentTimeMillis();
        if (now - wantedAt > 100) { // небо и время меняются медленно: не чаще 10 раз в секунду
            wantedAt = now;
            wanted = target();
        }
        int rgb = wanted;
        if (sync && SunsetSky.active()) {
            light = SunsetSky.brightness / 100f; // картинка неба ночью не темнеет — туман тоже
        }
        // Цвет меняется плавно, без скачков; после перерыва берётся сразу.
        float k = now - tintAt > 1_000 ? 1f : Polish.ease((now - tintAt) / 1000f, 2f);
        tintAt = now;
        shownR += (((rgb >> 16) & 255) / 255f - shownR) * k;
        shownG += (((rgb >> 8) & 255) / 255f - shownG) * k;
        shownB += ((rgb & 255) / 255f - shownB) * k;
        color.x += (shownR * light - color.x) * 0.85f;
        color.y += (shownG * light - color.y) * 0.85f;
        color.z += (shownB * light - color.z) * 0.85f;
    }
}
