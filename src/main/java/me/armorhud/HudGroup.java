package me.armorhud;

/** Блоки HUD, которые можно перетаскивать. dx и dy — сдвиг от места по умолчанию. */
public enum HudGroup {
    STATUS("Версия, FPS, здоровье"),
    ARMOR("Броня"),
    INFO("Информация"),
    EFFECTS("Эффекты"),
    KEYS("Клавиши и CPS"),
    PLATE("Верхняя плашка"),
    SESSION("Статистика"),
    TARGET("Окно цели"),
    COMPASS("Компас");

    public final String label;
    public int dx;
    public int dy;

    HudGroup(String label) {
        this.label = label;
    }
}
