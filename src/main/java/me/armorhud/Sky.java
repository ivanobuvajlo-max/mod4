package me.armorhud;

/** Пресеты неба. Цвета можно менять прямо здесь. */
public class Sky {
    public static final String[] NAMES = {"Обычное", "Розовый закат", "Фиолетовая ночь", "Неон", "Кровавое", "Космос", "Дымка"};

    // Цвет неба и свечения у горизонта для каждого пресета (по порядку).
    public static final int[] SKY = {0, 0xD9609F, 0x2A0F5E, 0x0FA8C8, 0x6E0A14, 0x03030C, 0x9FC0E0};
    public static final int[] GLOW = {0, 0xFFB35C, 0xB34DFF, 0x3DFFE0, 0xFF3020, 0x3040A0, 0xFFE2B0};

    public static int preset = 2;
    public static float brightness = 1.0f;
    public static float stars = 0.8f;

    public static void changePreset(int step) {
        preset = Math.floorMod(preset + step, NAMES.length);
    }

    public static void changeBrightness(float step) {
        brightness = Math.max(0.2f, Math.min(2.0f, brightness + step));
    }

    public static void changeStars(float step) {
        stars = Math.max(0f, Math.min(1f, stars + step));
    }

    /** Применяет яркость к цвету. */
    public static int shade(int rgb) {
        int red = Math.min(255, (int) (((rgb >> 16) & 255) * brightness));
        int green = Math.min(255, (int) (((rgb >> 8) & 255) * brightness));
        int blue = Math.min(255, (int) ((rgb & 255) * brightness));
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }
}
