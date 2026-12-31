package me.armorhud;

import me.armorhud.mixin.OverlayTextureAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

/**
 * Цвет вспышки урона. Строки 0..7 оверлей-текстуры — ступени затухания:
 * текстура переписывается только при смене настроек, в бою ничего не создаётся.
 */
public final class HitColor {
    public static final String[] NAMES = {"Тема", "Белый", "Голубой", "Фиолетовый", "Розовый", "Зелёный", "Золотой", "Своя"};
    private static final int[] COLORS = {0, 0xFFFFFF, 0x3DE0FF, 0xB34DFF, 0xFF4DA6, 0x4DFF9A, 0xFFC933, 0};
    private static final int VANILLA = 0xB2FF0000;
    public static final int LEVELS = 8;

    public static boolean enabled = false;
    public static int color = 0;
    public static int hue = 200;
    public static int alpha = 55; // %

    private static long applied = -1; // -1 — стоит ванильный красный

    private HitColor() {
    }

    private static int rgb() {
        if (color == 0) {
            return Theme.rgb() & 0xFFFFFF;
        }
        return color == NAMES.length - 1 ? java.awt.Color.HSBtoRGB(hue / 360f, 0.85f, 1f) & 0xFFFFFF : COLORS[color];
    }

    /** Раз в тик. */
    static void tick(MinecraftClient client) {
        long want = enabled ? (long) alpha << 32 | rgb() : -1;
        if (want == applied || client.gameRenderer == null) {
            return;
        }
        NativeImageBackedTexture texture = ((OverlayTextureAccessor) client.gameRenderer.getOverlayTexture()).armorhud$texture();
        NativeImage image = texture.getImage();
        if (image == null) {
            return;
        }
        int tint = enabled ? rgb() : 0;
        for (int y = 0; y < LEVELS; y++) {
            // Альфа оверлея — доля исходного цвета модели: чем меньше, тем сильнее вспышка.
            int keep = 255 - Math.round(255f * alpha / 100f * (y + 1) / LEVELS);
            int argb = enabled ? keep << 24 | tint : VANILLA;
            for (int x = 0; x < 16; x++) {
                image.setColorArgb(x, y, argb);
            }
        }
        texture.upload();
        applied = want;
    }

    /** Ступень затухания по остатку времени вспышки (1 — только что ударили). */
    public static int level(float left) {
        float x = Math.max(0f, Math.min(1f, left));
        float k = x * x; // резкий старт и долгий мягкий хвост
        return Math.round(k * (LEVELS - 1));
    }
}
