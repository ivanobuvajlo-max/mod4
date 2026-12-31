package me.armorhud.core;

import me.armorhud.render.CircleLut;

/** Единый источник цветов клиента. Все цвета в формате ARGB. */
public final class ThemeEngine {

    public enum Preset {
        CYBERPUNK("Cyberpunk Purple/Cyan", 0xFFB14DFF, 0xFF2DE2FF),
        ARCTIC("Arctic Blue/White", 0xFF3D8BFF, 0xFFEAF6FF),
        SUNSET("Sunset Gold/Pink", 0xFFFFC24A, 0xFFFF4DA6),
        EMERALD("Emerald Mint/Teal", 0xFF4DFFB0, 0xFF1FB6A8),
        LAVENDER("Lavender Ice", 0xFF9B7BFF, 0xFF64D2FF);

        public final String title;
        public final int primary;
        public final int secondary;

        Preset(String title, int primary, int secondary) {
            this.title = title;
            this.primary = primary;
            this.secondary = secondary;
        }
    }

    /** Полных циклов перелива в секунду. */
    private static final float FLOW_SPEED = 0.25f;
    /** Глубина пульсации яркости: 0 выключает. */
    private static final float PULSE = 0.10f;

    private static Preset preset = Preset.LAVENDER;
    private static int primaryColor = Preset.LAVENDER.primary;
    private static int secondaryColor = Preset.LAVENDER.secondary;

    private ThemeEngine() {
    }

    public static void apply(Preset next) {
        preset = next;
        primaryColor = next.primary;
        secondaryColor = next.secondary;
    }

    public static void step(int direction) {
        Preset[] all = Preset.values();
        apply(all[Math.floorMod(preset.ordinal() + direction, all.length)]);
    }

    public static Preset preset() {
        return preset;
    }

    public static int primaryColor() {
        return primaryColor;
    }

    public static int secondaryColor() {
        return secondaryColor;
    }

    /**
     * Цвет градиента. offset 0..1 задаёт позицию на фигуре; значения 0 и 1 дают один цвет,
     * поэтому на замкнутых кольцах нет шва.
     */
    public static int getGradientColor(float offset, float timeSeconds) {
        double phase = (offset + timeSeconds * FLOW_SPEED) * Math.PI * 2.0;
        float mix = (float) (0.5 - 0.5 * CircleLut.cos(phase));
        float light = 1.0f - PULSE + PULSE * (float) CircleLut.sin(timeSeconds * 2.4f);
        return lerp(primaryColor, secondaryColor, mix, light);
    }

    private static int lerp(int from, int to, float mix, float light) {
        int r = channel(from >> 16 & 255, to >> 16 & 255, mix, light);
        int g = channel(from >> 8 & 255, to >> 8 & 255, mix, light);
        int b = channel(from & 255, to & 255, mix, light);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int channel(int from, int to, float mix, float light) {
        return Math.max(0, Math.min(255, Math.round((from + (to - from) * mix) * light)));
    }
}
