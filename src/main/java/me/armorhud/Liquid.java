package me.armorhud;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import me.armorhud.mixin.RenderPipelinesAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;

/** Liquid Glass: копия кадра мира и шейдер, который преломляет и размывает её внутри панели. */
public class Liquid {
    public static boolean enabled = true;

    private static final Identifier ID = Identifier.of("armorhud", "liquid_backdrop");
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelinesAccessor.armorhud$texturedSnippet())
        .withLocation(Identifier.of("armorhud", "pipeline/liquid_glass"))
        .withFragmentShader(Identifier.of("armorhud", "core/liquid_glass"))
        .build();

    private static Backdrop backdrop;
    private static int width, height;

    private static class Backdrop extends AbstractTexture {
        Backdrop(int w, int h) {
            var device = RenderSystem.getDevice();
            glTexture = device.createTexture("armorhud liquid backdrop",
                GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, w, h, 1, 1);
            glTextureView = device.createTextureView(glTexture);
            sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
        }

        void copy(GpuTexture source, int w, int h) {
            RenderSystem.getDevice().createCommandEncoder()
                .copyTextureToTexture(source, glTexture, 0, 0, 0, 0, 0, w, h);
        }
    }

    /** Вызывается после мира и Bloom, до интерфейса: в кадре ещё нет ни HUD, ни меню. */
    public static void capture() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || Polish.lite() || client.world == null) {
            return;
        }
        var framebuffer = client.getFramebuffer();
        int w = framebuffer.textureWidth, h = framebuffer.textureHeight;
        if (backdrop == null || w != width || h != height) {
            backdrop = new Backdrop(w, h);
            width = w;
            height = h;
            client.getTextureManager().registerTexture(ID, backdrop); // старую текстуру менеджер закроет сам
        }
        backdrop.copy(framebuffer.getColorAttachment(), w, h);
    }

    public static boolean ready() {
        return enabled && !Polish.lite() && backdrop != null && MinecraftClient.getInstance().world != null;
    }

    /** Координаты и радиус — в настоящих пикселях экрана. Параметры шейдеру передаются через цвет вершин. */
    public static void draw(DrawContext c, int x, int y, int w, int h, int radius, float light, float opacity) {
        int color = 0xFF000000 | Math.min(255, radius) << 16 | (int) (light * 255) << 8 | (int) (opacity * 255);
        c.drawTexture(PIPELINE, ID, x, y, 0f, 0f, w, h, 1, 1, 1, 1, color);
    }
}
