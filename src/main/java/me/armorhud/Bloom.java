package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.client.util.ObjectAllocator;
import net.minecraft.util.Identifier;

/** Свечение ярких мест. Рисуется после мира и до HUD, поэтому интерфейс не мылится. */
public class Bloom {
    public static boolean enabled = true;
    public static int radius = 2;
    public static int intensity = 2;
    public static int threshold = 3;

    public static void render(ObjectAllocator pool) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.world == null) {
            return;
        }

        PostEffectProcessor effect = client.getShaderLoader().loadPostEffect(
            Identifier.of("armorhud", "bloom_" + radius + "_" + intensity + "_" + threshold),
            DefaultFramebufferSet.MAIN_ONLY
        );
        if (effect != null) {
            effect.render(client.getFramebuffer(), pool);
        }
    }
}
