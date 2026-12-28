package me.armorhud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;

/** Свой хотбар вместо ванильного. */
public class Hotbar {
    public static final String[] COLOR_NAMES = {"Свой у рисунка", "Как тема", "Белый", "Красный", "Оранжевый",
        "Золото", "Зелёный", "Голубой", "Синий", "Фиолетовый", "Розовый", "Радуга"};
    private static final int[] COLORS = {0xFFFFFF, 0xFF3048, 0xFF8A1F, 0xFFC845, 0x4CE06A, 0x45D5FF, 0x4A72FF,
        0xA95CFF, 0xFF6FB5};
    public static int style = 0;
    public static int color = 0;

    private static float shown;
    private static long last = System.nanoTime();

    public static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, vanilla -> (context, counter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (style == 0 || client.player == null || client.player.isSpectator()) {
                vanilla.render(context, counter);
            } else {
                draw(context, client);
            }
        });
    }

    private static int rgb() {
        if (color == 0) {
            return HotbarArt.ownColor(style);
        }
        if (color == 1) {
            return HitParticles.color();
        }
        if (color == COLOR_NAMES.length - 1) {
            return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000f, 0.65f, 1f) & 0xFFFFFF;
        }
        return COLORS[color - 2];
    }

    private static void draw(DrawContext context, MinecraftClient client) {
        int x = context.getScaledWindowWidth() / 2 - 91;
        int y = context.getScaledWindowHeight() - 22;
        double time = System.currentTimeMillis() % 1_000_000 / 1000.0;
        int rgb = rgb();
        int selected = client.player.getInventory().getSelectedSlot();

        // Рамка плавно переезжает к выбранной ячейке.
        long now = System.nanoTime();
        float seconds = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;
        shown += (selected - shown) * Math.min(1f, seconds * 18f);

        HotbarArt.back(context::fill, style, x, y, rgb, time);
        HotbarArt.selection(context::fill, style, x - 1 + Math.round(shown * 20), y, rgb, time);
        for (int i = 0; i < 9; i++) {
            item(context, client, client.player.getInventory().getStack(i), x + 3 + i * 20, y + 3);
        }

        // Полоска восстановления удара, если в настройках выбран индикатор у хотбара.
        float charge = client.player.getAttackCooldownProgress(0f);
        if (charge < 1f && client.options.getAttackIndicator().getValue() == AttackIndicator.HOTBAR) {
            context.fill(x + 40, y - 3, x + 142, y - 1, 0x90000000);
            context.fill(x + 41, y - 3, x + 41 + Math.round(100 * charge), y - 1, 0xFF000000 | rgb);
        }

        ItemStack off = client.player.getOffHandStack();
        if (!off.isEmpty()) {
            int left = client.player.getMainArm() == Arm.RIGHT ? x - 29 : x + 189;
            Ui.panel(context, left, y, 22, 22, 7, Theme.rgb(), 0.15f);
            context.fill(left + 5, y + 20, left + 17, y + 21, 0xFF000000 | rgb);
            item(context, client, off, left + 3, y + 3);
        }
    }

    private static void item(DrawContext context, MinecraftClient client, ItemStack stack, int x, int y) {
        if (!stack.isEmpty()) {
            // Подобранный предмет «подпрыгивает», как в обычном хотбаре.
            float bob = stack.getBobbingAnimationTime() - client.getRenderTickCounter().getTickProgress(false);
            if (bob > 0f) {
                float squeeze = 1f + bob / 5f;
                context.getMatrices().pushMatrix();
                context.getMatrices().translate(x + 8f, y + 12f);
                context.getMatrices().scale(1f / squeeze, (squeeze + 1f) / 2f);
                context.getMatrices().translate(-(x + 8f), -(y + 12f));
                context.drawItem(stack, x, y);
                context.getMatrices().popMatrix();
            } else {
                context.drawItem(stack, x, y);
            }
            context.drawStackOverlay(client.textRenderer, stack, x, y);
        }
    }
}
