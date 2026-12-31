package me.armorhud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** Здоровье у ников и настройка скорборда, боссбара и чата. */
public class HudTweaks {
    public static final String[] HEALTH_NAMES = {"Выкл", "Число", "Полоска"};
    public static int health = 0;
    public static boolean scoreboard = true;
    public static boolean bossbar = true;
    public static int scoreX = 0, scoreY = 0, scoreSize = 100;
    public static int bossY = 0, bossSize = 100;
    public static int chatX = 0, chatY = 0;

    public static void register() {
        wrap(VanillaHudElements.SCOREBOARD, () -> scoreboard, () -> scoreX, () -> scoreY, () -> scoreSize, 1f, 0.5f);
        wrap(VanillaHudElements.BOSS_BAR, () -> bossbar, () -> 0, () -> bossY, () -> bossSize, 0.5f, 0f);
        wrap(VanillaHudElements.CHAT, () -> true, () -> chatX, () -> chatY, () -> 100, 0f, 1f);
    }

    /** anchorX/anchorY — точка экрана (0..1), от которой идёт масштаб. */
    private static void wrap(Identifier id, java.util.function.BooleanSupplier shown,
            java.util.function.IntSupplier x, java.util.function.IntSupplier y, java.util.function.IntSupplier size,
            float anchorX, float anchorY) {
        HudElementRegistry.replaceElement(id, vanilla -> (context, counter) -> {
            if (!shown.getAsBoolean()) {
                return;
            }
            float px = context.getScaledWindowWidth() * anchorX;
            float py = context.getScaledWindowHeight() * anchorY;
            float scale = size.getAsInt() / 100f;
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(px + x.getAsInt(), py + y.getAsInt());
            context.getMatrices().scale(scale, scale);
            context.getMatrices().translate(-px, -py);
            vanilla.render(context, counter);
            context.getMatrices().popMatrix();
        });
    }

    /** Дописывает здоровье к нику. Виден там же, где и сам ник. */
    public static Text nametag(Entity entity, Text name) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (name == null || !(entity instanceof PlayerEntity player) || client.player == null
                || player == client.player) {
            return name;
        }
        // В толпе дальние ники не нужны: выходим до проверки видимости лучом.
        if (SpawnBoost.hideName(player.squaredDistanceTo(client.player))) {
            return null;
        }
        // За стеной ник не показывается совсем (обычная игра показывает его бледным).
        if (!Sight.canSee(client, player)) {
            return null;
        }
        if (health == 0) {
            return name;
        }
        float hp = player.getHealth() + player.getAbsorptionAmount();
        float part = player.getHealth() / Math.max(1f, player.getMaxHealth());
        Formatting color = part > 0.6f ? Formatting.GREEN : part > 0.3f ? Formatting.YELLOW : Formatting.RED;
        if (health == 1) {
            return name.copy().append(Text.literal("  " + Math.round(hp) + " ❤").formatted(color));
        }
        int full = Math.max(0, Math.min(10, Math.round(part * 10)));
        return name.copy().append(Text.literal("  " + "|".repeat(full)).formatted(color))
            .append(Text.literal("|".repeat(10 - full)).formatted(Formatting.DARK_GRAY));
    }
}
