package me.armorhud;

/** Темы оформления: у каждой основной и светлый цвет. Фон выводится из основного. */
public class Theme {
    public static final String[] NAMES = {
        "Белое стекло", "Ледяное озеро", "Дымчатый синий", "Сиреневый туман",
        "Зимний закат", "Аквамарин", "Вишнёвый сад", "Мята", "Лаванда и лёд"
    };
    private static final int[] ACCENT = {0xA8D4FF, 0x9FE3F5, 0x4F8FE0, 0xD48BE0, 0xFF8FB4, 0x45D6C4, 0xFF6B78, 0x8EE09A, 0x9B7BFF};
    private static final int[] SOFT = {0xF2F8FF, 0xD8F6FF, 0x9CC4FF, 0xEDC4F5, 0xFFC4D6, 0xA8F5EA, 0xFFB0B6, 0xC8F7CE, 0x64D2FF};

    public static int current = 8;

    public static int rgb() {
        return ACCENT[current];
    }

    public static int accent() {
        return 0xFF000000 | ACCENT[current];
    }

    public static int soft() {
        return 0xFF000000 | SOFT[current];
    }

    /** Тёмный оттенок темы: mix от 0 (почти чёрный) до 1 (сам цвет), alpha 0..255. */
    public static int shade(float mix, int alpha) {
        int color = ACCENT[current];
        int red = (int) (14 + (((color >> 16) & 255) - 14) * mix);
        int green = (int) (13 + (((color >> 8) & 255) - 13) * mix);
        int blue = (int) (18 + ((color & 255) - 18) * mix);
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    /** Фон элементов HUD. */
    public static int hud() {
        return shade(0.06f, 0xA0);
    }
}
