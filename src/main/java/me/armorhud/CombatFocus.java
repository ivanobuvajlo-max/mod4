package me.armorhud;

import net.minecraft.client.MinecraftClient;

/**
 * Combat Focus: во время боя декоративные эффекты гаснут до 15%.
 * Бой начинается с удара или полученного урона и длится 4 с после последнего.
 */
public final class CombatFocus {
    public static boolean enabled = true;

    private static final float LOW = 0.15f;
    private static final long HOLD = 4_000;    // мс после последнего удара
    private static final float FADE_OUT = 0.2f; // с
    private static final float FADE_IN = 0.8f;  // с

    private static long lastCombat;
    private static boolean fought;
    private static int lastHurt;
    private static float value = 1f;
    private static long lastNanos = System.nanoTime();
    /** true, пока рисуется декорация: тогда кисти (Glow, Lines, Solid) умножают альфу. */
    private static boolean decor;

    private CombatFocus() {
    }

    static void hit() {
        lastCombat = System.currentTimeMillis();
        fought = true;
    }

    static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            fought = false;
            lastHurt = 0;
            value = 1f;
            return;
        }
        int hurt = client.player.hurtTime;
        if (hurt > lastHurt) {
            hit();
        }
        lastHurt = hurt;
    }

    static boolean active() {
        return enabled && fought && System.currentTimeMillis() - lastCombat < HOLD;
    }

    /** Текущая непрозрачность декораций 0.15..1. */
    public static float alpha() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
        float goal = active() ? LOW : 1f;
        if (value > goal) {
            value = Math.max(goal, value - dt * (1f - LOW) / FADE_OUT);
        } else if (value < goal) {
            value = Math.min(goal, value + dt * (1f - LOW) / FADE_IN);
        }
        return value;
    }

    static void decor(boolean on) {
        decor = on;
    }

    static float scale(float a) {
        return decor ? a * alpha() : a;
    }

    static int apply(int argb) {
        return decor ? fade(argb, alpha()) : argb;
    }

    static int fade(int argb, float k) {
        return (int) ((argb >>> 24) * k) << 24 | argb & 0x00FFFFFF;
    }
}
