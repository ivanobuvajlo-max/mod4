package me.armorhud;

/** Блоки HUD, которые можно перетаскивать. dx и dy — сдвиг от места по умолчанию. */
public enum HudGroup {
    STATUS("Version, FPS, health", "Версия, FPS, здоровье"),
    ARMOR("Armor", "Броня"),
    INFO("Information", "Информация"),
    EFFECTS("Effects", "Эффекты"),
    KEYS("Keystrokes & CPS", "Клавиши и CPS"),
    PLATE("Top Plate", "Верхняя плашка"),
    SESSION("Statistics", "Статистика"),
    TARGET("Target Card", "Карточка цели"),
    COMPASS("Compass", "Компас"),
    WATERMARK("Watermark", "Водяной знак"),
    BARS("Health and armor bars", "Полоски здоровья и брони"),
    /** Позиция мини-плеера хранится в процентах (MiniPlayer.x/y), dx и dy не используются. */
    PLAYER("Mini Player", "Мини-плеер");

    public final String label;
    public final String labelRu;
    public int dx;
    public int dy;
    /** Свой размер блока, %. Умножается на общий HUD Scale. У мини-плеера вместо него Music.hudScale. */
    public int scale = 100;

    static final int MIN_SCALE = 70, MAX_SCALE = 150;

    HudGroup(String label, String labelRu) {
        this.label = label;
        this.labelRu = labelRu;
    }
}
