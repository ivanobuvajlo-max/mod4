package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;

/** Список активных эффектов с таймерами справа. */
public class EffectsPanel {
    private static final java.util.Map<Object, Memo[]> MEMOS = new java.util.IdentityHashMap<>();

    public static void draw(DrawContext context, MinecraftClient client) {
        int y = 56; // ниже ванильных значков эффектов

        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            if (Fullbright.ours(effect)) continue;
            Memo[] memo = MEMOS.computeIfAbsent(effect.getEffectType().value(), k -> new Memo[] {new Memo(), new Memo()});
            if (memo[0].stale(effect.getAmplifier())) {
                String base = effect.getEffectType().value().getName().getString();
                memo[0].text = effect.getAmplifier() > 0 ? base + " " + (effect.getAmplifier() + 1) : base;
            }
            String name = memo[0].text;

            // В одной секунде 20 тиков.
            int seconds = effect.getDuration() / 20;
            if (memo[1].stale(effect.isInfinite() ? -1 : seconds)) {
                memo[1].text = effect.isInfinite() ? "∞" : seconds / 60 + ":" + InfoPanel.two(seconds % 60);
            }
            String time = memo[1].text;

            int nameWidth = Txt.width(Fonts.get(), name);
            int timeWidth = Txt.width(Fonts.get(), time);
            int width = Math.max(90, nameWidth + timeWidth + 20);
            int x = context.getScaledWindowWidth() - width - 4;

            int effectColor = 0xFF000000 | effect.getEffectType().value().getColor();
            boolean endingSoon = !effect.isInfinite() && seconds < 10;
            int timeColor = endingSoon ? 0xFFFF4466 : Theme.soft();

            Ui.panel(context, x, y, width, 14, 5, Theme.rgb(), 0.1f);
            context.fill(x, y, x + 2, y + 14, effectColor);
            Txt.draw(context, Fonts.of(context), name, x + 6, y + 3, 0xFFFFFFFF);
            Txt.draw(context, Fonts.of(context), time, x + width - 4 - timeWidth, y + 3, timeColor);

            y += 16;
        }
    }
}
