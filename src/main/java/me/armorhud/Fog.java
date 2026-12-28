package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;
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
    public static int dustAmount = 3;  // штук за тик
    public static int dustRadius = 12; // блоков

    private static float shownR, shownG, shownB;
    private static long tintAt;

    /** Цвет выбранного пункта; «Переливы» плавно гуляют от голубого к розовому. */
    private static int target() {
        long now = System.currentTimeMillis();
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

    /** Для колорпикера: текущий «свой» цвет в формате 0xRRGGBB. */
    public static int customColor() {
        return java.awt.Color.HSBtoRGB(hue / 360f, saturation / 100f, value / 100f) & 0xFFFFFF;
    }

    /** Для колорпикера: задаёт цвет 0xRRGGBB и включает пункт «Свой». */
    public static void setCustomColor(int rgb) {
        float[] hsb = java.awt.Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, null);
        hue = Math.round(hsb[0] * 360f);
        saturation = Math.round(hsb[1] * 100f);
        value = Math.round(hsb[2] * 100f);
        preset = COLORS.length;
    }

    /** Метка в альфе цвета: по ней fog.glsl включает плавную кривую и узнаёт плотность. */
    public static float marker() {
        return 0.999f + Math.max(1, Math.min(10, level)) * 0.00005f;
    }

    /** Смешивает цвет тумана игры с выбранным. Ночью туман остаётся тёмным. */
    public static void tint(Vector4f color) {
        float light = Math.max(0.15f, Math.min(1f, Math.max(color.x, Math.max(color.y, color.z))));
        int rgb = target();
        long now = System.currentTimeMillis();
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

    /** Несколько пылинок вокруг игрока каждый тик. */
    public static void spawnDust(MinecraftClient client) {
        if (!dust || client.world == null || client.player == null || client.isPaused()) {
            return;
        }
        var type = switch (dustType) {
            case 1 -> ParticleTypes.END_ROD;
            case 2 -> ParticleTypes.CHERRY_LEAVES;
            case 3 -> ParticleTypes.SNOWFLAKE;
            case 4 -> ParticleTypes.SOUL_FIRE_FLAME;
            default -> ParticleTypes.WHITE_ASH;
        };
        int amount = Polish.lite() ? Math.max(1, dustAmount / 2) : dustAmount;
        for (int i = 0; i < amount; i++) {
            double x = client.player.getX() + (Math.random() - 0.5) * 2 * dustRadius;
            double y = client.player.getY() + Math.random() * 8;
            double z = client.player.getZ() + (Math.random() - 0.5) * 2 * dustRadius;
            client.world.addParticleClient(type, x, y, z, 0, 0, 0);
        }
    }
}
