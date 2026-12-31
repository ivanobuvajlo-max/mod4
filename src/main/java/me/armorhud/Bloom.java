package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.util.Identifier;

/** Свечение ярких мест. Рисуется после мира и до HUD, поэтому интерфейс не мылится. */
public class Bloom {
    public static boolean enabled = false;
    public static int radius = 2;
    public static int intensity = 1;
    public static int threshold = 80; // яркость в процентах, 50..95

    private static Identifier cachedId;
    private static int cachedKey = -1;

    private static Identifier id() {
        int step = (threshold - 50) / 5 + 1;
        int key = radius * 10_000 + intensity * 100 + step;
        if (key != cachedKey) {
            cachedKey = key;
            cachedId = Identifier.of("armorhud", "bloom_" + radius + "_" + intensity + "_" + step);
        }
        return cachedId;
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || EffectBloom.replaces() || Ultra.enabled || client.world == null) {
            return;
        }

        PostEffectProcessor effect = client.getShaderLoader().loadPostEffect(
            id(),
            DefaultFramebufferSet.MAIN_ONLY
        );
        if (effect != null) {
            effect.render(client.getFramebuffer(), PostPool.POOL);
        }
    }
}
