package me.armorhud;

/** Масштаб и цвет HUD, рамка выделенного блока. */
public class Style {
    public static final String[] COLOR_NAMES = {"Стандарт", "Белый", "Фиолетовый", "Голубой", "Зелёный", "Розовый"};
    private static final int[] COLORS = {0, 0xFFFFFFFF, 0xFFC9A6FF, 0xFF7FE8FF, 0xFF9DFFCB, 0xFFFF9DCB};

    public static int scale = 100;      // проценты
    public static int textColor = 0;
    public static int outlineColor = 0; // 0 — как в игре
    public static boolean background = false;  // подложка под инфо-строками
    public static boolean targetColor = false; // красный прицел на мобе
    public static int outlineWidth = 1; // множитель толщины

    /** Выбранный цвет текста или исходный, если выбран «Стандарт». */
    public static int text(int original) {
        return textColor == 0 ? original : COLORS[textColor];
    }

    public static int outline(int original) {
        return outlineColor == 0 ? original : COLORS[outlineColor];
    }
}
