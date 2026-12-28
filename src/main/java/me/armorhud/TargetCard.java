package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

/**
 * Стеклянное окошко о цели под прицелом. Показывает то, что и так видно в игре:
 * ник, лицо, броню и предметы в руках. Здоровье — только у мобов.
 */
public class TargetCard {
    public static boolean enabled = false;
    public static final int WIDTH = 132;
    public static final int HEIGHT = 46;

    private static final long HOLD = 600;  // сколько держится после отвода прицела, мс
    private static final long ANIM = 160;  // появление и исчезновение, мс

    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
        EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

    private static LivingEntity target;
    private static long appearedAt;
    private static long lastSeen;

    public static void draw(DrawContext context, MinecraftClient client) {
        long now = System.currentTimeMillis();
        if (client.targetedEntity instanceof LivingEntity living && !living.isInvisible()) {
            if (living != target) {
                appearedAt = now;
            }
            target = living;
            lastSeen = now;
        }
        if (target == null || now - lastSeen > HOLD || !target.isAlive() || target.isInvisible()
                || target.isRemoved()) {
            target = null;
            return;
        }

        float in = Math.min(1f, (now - appearedAt) / (float) ANIM);
        float out = Math.min(1f, (HOLD - (now - lastSeen)) / (float) ANIM);
        float shown = Math.max(0f, Math.min(in, out));
        float scale = 0.85f + 0.15f * shown;

        int x = context.getScaledWindowWidth() / 2 + 24;
        int y = context.getScaledWindowHeight() / 2 + 20;

        // Окошко «вырастает» из своей середины.
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x + WIDTH / 2f, y + HEIGHT / 2f);
        context.getMatrices().scale(scale, scale);
        context.getMatrices().translate(-(x + WIDTH / 2f), -(y + HEIGHT / 2f));

        glass(context, x, y);

        int textX = x + 8;
        if (target instanceof AbstractClientPlayerEntity player) {
            PlayerSkinDrawer.draw(context, player.getSkin(), x + 7, y + 6, 16);
            textX = x + 28;
        }

        String name = target.getName().getString();
        name = client.textRenderer.trimToWidth(name, x + WIDTH - 7 - textX);
        context.drawTextWithShadow(client.textRenderer, name, textX, y + 6, 0xFFFFFFFF);

        if (target instanceof PlayerEntity) {
            context.drawTextWithShadow(client.textRenderer, "Игрок", textX, y + 16, Theme.soft());
        } else {
            health(context, client, textX, y + 16, x + WIDTH - 8);
        }

        int itemX = x + 8;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = target.getEquippedStack(slot);
            context.fill(itemX - 1, y + 27, itemX + 17, y + 43, 0x22FFFFFF);
            if (!stack.isEmpty()) {
                context.drawItem(stack, itemX, y + 27);
            }
            itemX += 20;
        }
        context.getMatrices().popMatrix();
    }

    /** Имитация «жидкого стекла»: прозрачная подложка, светлая кромка и бегущий блик. */
    private static void glass(DrawContext context, int x, int y) {
        Ui.panel(context, x, y, WIDTH, HEIGHT, 11, Theme.rgb(), 0.35f);

        int shine = (int) (System.currentTimeMillis() / 14 % (WIDTH + 90)) - 45;
        for (int i = 0; i < 18; i++) {
            int column = x + shine + i;
            if (column > x + 8 && column < x + WIDTH - 8) {
                int alpha = 22 - Math.abs(i - 9) * 2;
                context.fill(column, y + 2, column + 1, y + HEIGHT - 2, alpha << 24 | 0xFFFFFF);
            }
        }
    }

    private static void health(DrawContext context, MinecraftClient client, int x, int y, int right) {
        float health = target.getHealth();
        float part = Math.max(0f, Math.min(1f, health / target.getMaxHealth()));
        String text = (int) Math.ceil(health) + " HP";
        int barEnd = right - client.textRenderer.getWidth(text) - 5;
        int color = part > 0.5f ? 0xFF55FF88 : part > 0.2f ? 0xFFFFCC33 : 0xFFFF4466;

        context.fill(x, y + 3, barEnd, y + 6, 0x60000000);
        context.fill(x, y + 3, x + (int) ((barEnd - x) * part), y + 6, color);
        context.drawTextWithShadow(client.textRenderer, text, barEnd + 5, y, 0xFFFFFFFF);
    }
}
