package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Подсветка PvP-предметов в слотах и секунды перезарядки поверх иконки. */
public final class SlotMarks {
    private SlotMarks() {
    }

    public static boolean highlight = true;
    public static boolean seconds = true;

    private static final Item[] ITEMS = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
        Items.ENDER_PEARL, Items.CHORUS_FRUIT};
    private static final int[] COLORS = {0xFFD24A, 0xFFB020, 0xE060FF, 0x30D8B0, 0xB070FF};
    // Наблюдение за перезарядкой: скорость убывания даёт остаток в секундах на любом сервере.
    private static final float[] FIRST = new float[ITEMS.length], LAST = new float[ITEMS.length];
    private static final long[] SINCE = new long[ITEMS.length];

    private static int index(ItemStack stack) {
        for (int i = 0; i < ITEMS.length; i++) {
            if (stack.isOf(ITEMS[i])) {
                return i;
            }
        }
        return -1;
    }

    public static void back(DrawContext c, ItemStack stack, int x, int y) {
        int i = highlight && !stack.isEmpty() ? index(stack) : -1;
        if (i < 0) {
            return;
        }
        int rgb = COLORS[i];
        c.fill(x, y, x + 16, y + 16, 0x38000000 | rgb);
        c.fill(x, y, x + 16, y + 1, 0xC0000000 | rgb);
        c.fill(x, y + 15, x + 16, y + 16, 0xC0000000 | rgb);
        c.fill(x, y + 1, x + 1, y + 15, 0x80000000 | rgb);
        c.fill(x + 15, y + 1, x + 16, y + 15, 0x80000000 | rgb);
    }

    public static void front(DrawContext c, ItemStack stack, int x, int y) {
        var client = MinecraftClient.getInstance();
        int i = seconds && !stack.isEmpty() && client.player != null ? index(stack) : -1;
        if (i < 0) {
            return;
        }
        float left = client.player.getItemCooldownManager().getCooldownProgress(stack, 0f);
        long now = System.currentTimeMillis();
        if (left <= 0f) {
            LAST[i] = 0f;
            return;
        }
        if (left > LAST[i] + 0.001f) {
            FIRST[i] = left;
            SINCE[i] = now;
        }
        LAST[i] = left;
        float gone = FIRST[i] - left;
        if (gone <= 0f || now - SINCE[i] < 120) {
            return; // ещё мало данных для оценки
        }
        float remain = left * (now - SINCE[i]) / gone / 1000f;
        String text = remain < 10f ? Math.round(remain * 10) / 10f + "" : Math.round(remain) + "";
        var font = client.textRenderer;
        c.drawTextWithShadow(font, text, x + 8 - font.getWidth(text) / 2, y + 4, 0xFFFFFFFF);
    }
}
