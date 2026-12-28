package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

/** Full Bright: скрытое бесконечное ночное зрение только на твоём клиенте. */
public class Fullbright {
    public static boolean enabled = false;

    public static boolean ours(StatusEffectInstance e) {
        return e != null && e.getEffectType() == StatusEffects.NIGHT_VISION
            && e.isInfinite() && !e.shouldShowIcon();
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null) {
            return;
        }
        StatusEffectInstance now = client.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (enabled && now == null) {
            client.player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.NIGHT_VISION, StatusEffectInstance.INFINITE, 0, false, false, false));
        } else if (!enabled && ours(now)) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }
}
