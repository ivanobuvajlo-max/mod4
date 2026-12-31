package me.armorhud;

import net.minecraft.client.MinecraftClient;

/** Ореол вокруг всех эффектов мода: крылья, шляпы, нимб, линии, шлейфы. Ночью ярче. */
public class BloomFx {
    public static boolean enabled = true;
    public static int strength = 70; // %
    public static boolean nightBoost = true;

    /** Текущая сила свечения: 0 — выключено. */
    static float level() {
        if (!enabled || Polish.lite()) {
            return 0f;
        }
        return strength / 100f * (1f + (nightBoost ? 0.4f * night() : 0f));
    }

    /** 0 днём, 1 ночью, в сумерках плавный переход. */
    private static float night() {
        var world = MinecraftClient.getInstance().world;
        if (world == null) {
            return 0f;
        }
        long day = world.getTimeOfDay() % 24_000;
        float dusk = (day - 12_000) / 1_500f;
        float dawn = (23_500 - day) / 1_500f;
        return Math.max(0f, Math.min(1f, Math.min(dusk, dawn)));
    }
}
