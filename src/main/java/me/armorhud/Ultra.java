package me.armorhud;

/**
 * Ultra FPS для слабых ПК. Настройки игрока не переписываются: пока режим включён,
 * тяжёлые эффекты сами спрашивают этот флаг. Выключили — всё как было.
 */
public final class Ultra {
    public static boolean enabled = false;
    public static final int DUST_LIMIT = 40;

    private Ultra() {
    }

    public static void toggle() {
        enabled = !enabled;
        if (enabled) {
            Liquid.release();   // буфер размытия в видеопамяти больше не нужен
            PostPool.release();
            DualBlur.release();
        }
    }

    /** Непрозрачная тёмная плашка; light 0..1 подмешивает цвет акцента (наведение, выбор). */
    static int solid(int tint, float light) {
        return Solid.mix(0x171A24, tint & 0xFFFFFF, 0.4f * Math.max(0f, Math.min(1f, light))) | 0xFF000000;
    }
}
