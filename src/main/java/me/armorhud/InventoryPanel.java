package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;

/** Окошко с тремя рядами инвентаря. Положение в процентах от свободного места. */
public class InventoryPanel {
    public static boolean enabled = false;
    public static int x = 100;
    public static int y = 100;

    public static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.player == null || client.options.hudHidden || client.player.isSpectator()) {
            return;
        }
        int width = 9 * 18 + 8;
        int height = 3 * 18 + 18;
        int left = (context.getScaledWindowWidth() - width) * x / 100;
        int top = (context.getScaledWindowHeight() - height) * y / 100;

        Ui.panel(context, left, top, width, height, 8, Theme.rgb(), 0.15f);
        context.drawTextWithShadow(client.textRenderer, "Инвентарь", left + 6, top + 4, Theme.accent());
        for (int i = 0; i < 27; i++) {
            int sx = left + 4 + (i % 9) * 18;
            int sy = top + 14 + (i / 9) * 18;
            context.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x28FFFFFF);
            ItemStack stack = client.player.getInventory().getStack(9 + i);
            if (!stack.isEmpty()) {
                context.drawItem(stack, sx + 1, sy + 1);
                context.drawStackOverlay(client.textRenderer, stack, sx + 1, sy + 1);
            }
        }
    }
}
