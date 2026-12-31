package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/** Мигающее предупреждение, когда прочность вещи 10% или меньше. */
public class Warnings {
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
        EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

    private static final String[] TEXT = new String[SLOTS.length];
    private static final String[] NAME = new String[SLOTS.length];
    private static final int[] LEFT = new int[SLOTS.length];
    private static final ItemStack[] STACK = new ItemStack[SLOTS.length];

    public static void draw(DrawContext context, MinecraftClient client) {
        int y = context.getScaledWindowHeight() - 72;

        for (int i = 0; i < SLOTS.length; i++) {
            EquipmentSlot slot = SLOTS[i];
            ItemStack stack = client.player.getEquippedStack(slot);
            if (stack.isEmpty() || !stack.isDamageable()) {
                continue;
            }

            int left = stack.getMaxDamage() - stack.getDamage();
            if (left * 10 > stack.getMaxDamage()) {
                continue;
            }

            if (TEXT[i] == null || STACK[i] != stack || LEFT[i] != left) {
                STACK[i] = stack;
                LEFT[i] = left;
                NAME[i] = stack.getName().getString();
                TEXT[i] = "Скоро сломается: " + NAME[i] + " (" + left + ")";
            }
            String text = TEXT[i];
            int x = (context.getScaledWindowWidth() - Txt.width(Fonts.get(), text)) / 2;
            int color = System.currentTimeMillis() / 400 % 2 == 0 ? 0xFFFF4466 : 0xFFFFCC33;
            context.drawTextWithShadow(Fonts.of(context), text, x, y, color);
            y -= 11;
        }
    }
}
