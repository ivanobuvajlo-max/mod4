package me.armorhud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Значки разделов и карточек меню: обычные предметы Minecraft. */
public class Icons {
    private static final String[] WORDS = {
        "Плащ", "Крыл", "Звук", "Небо", "Звёзд", "Туман", "Пылинк", "Свечение", "Сияние", "Частиц",
        "Меч", "Кирка", "Топор", "Прыж", "Стрел", "Шляпа", "Нимб", "Шлейф", "огонь", "щит",
        "Компас", "Броня", "Здоровье", "FPS", "Часы", "время", "Координаты", "Биом", "Тема", "Профиль"};
    private static final Item[] ITEMS = {
        Items.ELYTRA, Items.FEATHER, Items.NOTE_BLOCK, Items.ENDER_EYE, Items.NETHER_STAR, Items.PHANTOM_MEMBRANE,
        Items.GLOWSTONE_DUST, Items.GLOWSTONE, Items.END_CRYSTAL, Items.BLAZE_POWDER,
        Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.RABBIT_FOOT, Items.ARROW,
        Items.LEATHER_HELMET, Items.GOLD_INGOT, Items.FIREWORK_ROCKET, Items.CAMPFIRE, Items.SHIELD,
        Items.COMPASS, Items.IRON_CHESTPLATE, Items.GOLDEN_APPLE, Items.REDSTONE, Items.CLOCK, Items.CLOCK,
        Items.MAP, Items.GRASS_BLOCK, Items.PAINTING, Items.BOOK};

    private static Item tabItem(String tab) {
        return switch (tab) {
            case "Визуалы" -> Items.NETHER_STAR;
            case "Небо" -> Items.CLOCK;
            case "HUD" -> Items.PAINTING;
            case "Инфо" -> Items.BOOK;
            case "Прицел" -> Items.SPYGLASS;
            case "Меч" -> Items.DIAMOND_SWORD;
            case "Анимации" -> Items.BLAZE_ROD;
            case "Мир" -> Items.GRASS_BLOCK;
            case "Цель" -> Items.TARGET;
            case "Паки" -> Items.CHEST;
            default -> Items.COMPARATOR;
        };
    }

    public static void draw(DrawContext c, String tab, String name, float x, float y, float scale) {
        Item item = tabItem(tab);
        for (int i = 0; i < WORDS.length; i++) {
            if (name.contains(WORDS[i])) {
                item = ITEMS[i];
                break;
            }
        }
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(scale, scale);
        c.drawItem(new ItemStack(item), 0, 0);
        c.getMatrices().popMatrix();
    }
}
