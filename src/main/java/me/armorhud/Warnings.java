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

    public static void draw(DrawContext context, MinecraftClient client) {
        int y = context.getScaledWindowHeight() - 72;

        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (stack.isEmpty() || !stack.isDamageable()) {
                continue;
            }

            int left = stack.getMaxDamage() - stack.getDamage();
            if (left * 10 > stack.getMaxDamage()) {
                continue;
            }

            String text = "Скоро сломается: " + stack.getName().getString() + " (" + left + ")";
            int x = (context.getScaledWindowWidth() - client.textRenderer.getWidth(text)) / 2;
            int color = System.currentTimeMillis() / 400 % 2 == 0 ? 0xFFFF4466 : 0xFFFFCC33;
            context.drawTextWithShadow(client.textRenderer, text, x, y, color);
            y -= 11;
        }
    }
}
