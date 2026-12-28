package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;

/** Список активных эффектов с таймерами справа. */
public class EffectsPanel {

    public static void draw(DrawContext context, MinecraftClient client) {
        int y = 56; // ниже ванильных значков эффектов

        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            if (Fullbright.ours(effect)) continue;
            String name = effect.getEffectType().value().getName().getString();
            if (effect.getAmplifier() > 0) {
                name += " " + (effect.getAmplifier() + 1);
            }

            // В одной секунде 20 тиков.
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfinite()
                ? "∞"
                : String.format("%d:%02d", seconds / 60, seconds % 60);

            int nameWidth = client.textRenderer.getWidth(name);
            int timeWidth = client.textRenderer.getWidth(time);
            int width = Math.max(90, nameWidth + timeWidth + 20);
            int x = context.getScaledWindowWidth() - width - 4;

            int effectColor = 0xFF000000 | effect.getEffectType().value().getColor();
            boolean endingSoon = !effect.isInfinite() && seconds < 10;
            int timeColor = endingSoon ? 0xFFFF4466 : Theme.soft();

            Ui.panel(context, x, y, width, 14, 5, Theme.rgb(), 0.1f);
            context.fill(x, y, x + 2, y + 14, effectColor);
            context.drawTextWithShadow(client.textRenderer, name, x + 6, y + 3, 0xFFFFFFFF);
            context.drawTextWithShadow(client.textRenderer, time, x + width - 4 - timeWidth, y + 3, timeColor);

            y += 16;
        }
    }
}
