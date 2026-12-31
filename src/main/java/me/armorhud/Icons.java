package me.armorhud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Значки разделов и карточек меню: обычные предметы Minecraft. */
public class Icons {
    private static final String[] WORDS = {
        "Cape", "Wing", "Sound", "Sky", "Star", "Fog", "Dust", "Glow", "Aurora", "Particle",
        "Sword", "Pickaxe", "Axe", "Jump", "Arrow", "Hat", "Halo", "Trail", "Fire", "Shield",
        "Compass", "Armor", "Health", "FPS", "Clock", "Time", "Coords", "Biome", "Theme", "Profile"};
    private static final Item[] ITEMS = {
        Items.ELYTRA, Items.FEATHER, Items.NOTE_BLOCK, Items.ENDER_EYE, Items.NETHER_STAR, Items.PHANTOM_MEMBRANE,
        Items.GLOWSTONE_DUST, Items.GLOWSTONE, Items.END_CRYSTAL, Items.BLAZE_POWDER,
        Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.RABBIT_FOOT, Items.ARROW,
        Items.LEATHER_HELMET, Items.GOLD_INGOT, Items.FIREWORK_ROCKET, Items.CAMPFIRE, Items.SHIELD,
        Items.COMPASS, Items.IRON_CHESTPLATE, Items.GOLDEN_APPLE, Items.REDSTONE, Items.CLOCK, Items.CLOCK,
        Items.MAP, Items.GRASS_BLOCK, Items.PAINTING, Items.BOOK};

    private static final java.util.Map<Item, ItemStack> STACKS = new java.util.IdentityHashMap<>();

    private static Item tabItem(String tab) {
        return switch (tab) {
            case "Combat" -> Items.TARGET;
            case "Visuals" -> Items.NETHER_STAR;
            case "Particles" -> Items.BLAZE_POWDER;
            case "HUD" -> Items.PAINTING;
            case "Music" -> Items.NOTE_BLOCK;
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
        if (Ui.fade < 1f) { // предметы нельзя сделать прозрачными: они вырастают из центра
            c.getMatrices().translate(8f, 8f);
            c.getMatrices().scale(Ui.fade, Ui.fade);
            c.getMatrices().translate(-8f, -8f);
        }
        c.drawItem(STACKS.computeIfAbsent(item, ItemStack::new), 0, 0);
        c.getMatrices().popMatrix();
    }
}
