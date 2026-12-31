package me.armorhud;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import java.util.Set;
import me.armorhud.mixin.RenderPipelinesAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.FrameGraphBuilder;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.util.Handle;
import net.minecraft.util.Identifier;

/**
 * Liquid Glass: копия кадра мира в 1/4 разрешения, размытая Dual Kawase (вниз и вверх).
 * Проход блюра работает только пока открыто меню:
 * в обычной игре кадр не копируется вовсе.
 */
public class Liquid {
    public static boolean enabled = true;

    private static final int DOWNSAMPLE = 4;
    private static final Identifier ID = Identifier.of("armorhud", "liquid_backdrop");
    private static final Identifier BLUR = Identifier.of("armorhud", "liquid_blur");
    private static final Identifier FULL = Identifier.of("armorhud", "liquid_full");
    private static final Identifier OUT = Identifier.of("armorhud", "liquid_out");
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelinesAccessor.armorhud$texturedSnippet())
        .withLocation(Identifier.of("armorhud", "pipeline/liquid_glass"))
        .withFragmentShader(Identifier.of("armorhud", "core/liquid_glass"))
        .build();

    private static Backdrop backdrop;
    private static long capturedAt;
    private static SimpleFramebuffer blurTarget;
    private static int width, height;
    private static boolean fresh;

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

    /** Освобождает FBO размытия при выходе из мира. Буферы пересоздаются при следующем входе. */
    public static void release() {
        if (blurTarget != null) {
            blurTarget.delete();
            blurTarget = null;
        }
        fresh = false;
        width = 0;
        height = 0;
    }

    /** Вызывается после мира и Bloom, до интерфейса: в кадре ещё нет ни HUD, ни меню. */
    public static void capture() {
        boolean had = fresh;
        fresh = false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen == null && blurTarget != null) {
            release(); // в игре без меню буфер размытия не держим в видеопамяти
        }
        if (client.currentScreen == null) {
            DualBlur.release();
        }
        if (!enabled || Polish.lite() || client.world == null || client.currentScreen == null
                || !client.currentScreen.getClass().getName().startsWith("me.armorhud.")) {
            return;
        }
        Framebuffer framebuffer = client.getFramebuffer();
        int w = framebuffer.textureWidth, h = framebuffer.textureHeight;
        int sw = Math.max(1, w / DOWNSAMPLE), sh = Math.max(1, h / DOWNSAMPLE);
        if (backdrop == null || w != width || h != height) {
            if (blurTarget != null) {
                blurTarget.delete();
            }
            blurTarget = new SimpleFramebuffer("armorhud liquid blur", sw, sh, false);
            backdrop = new Backdrop(sw, sh);
            width = w;
            height = h;
            client.getTextureManager().registerTexture(ID, backdrop); // старую текстуру менеджер закроет сам
        }
        long now = System.nanoTime();
        if (had && now - capturedAt < 16_000_000L) {
            fresh = true; // при высоком FPS годится прошлый снимок
            return;
        }
        // Не храним в поле: при перезагрузке ресурсов (F3+T, смена пака) старый эффект закрывается.
        // ShaderLoader кэширует его сам.
        PostEffectProcessor blur = client.getShaderLoader().loadPostEffect(BLUR, Set.of(PostEffectProcessor.MAIN, FULL, OUT));
        if (blur == null) {
            return;
        }

        // Цепочка: полный кадр -> вниз в 1/4 -> вверх -> маленький буфер.
        FrameGraphBuilder graph = new FrameGraphBuilder();
        Handle<Framebuffer> full = graph.createObjectNode("armorhud liquid full", framebuffer);
        Handle<Framebuffer> out = graph.createObjectNode("armorhud liquid out", blurTarget);
        blur.render(graph, sw, sh, new PostEffectProcessor.FramebufferSet() {
            @Override
            public void set(Identifier id, Handle<Framebuffer> handle) {
                // внешние цели не переназначаются: буферы принадлежат моду
            }

            @Override
            public Handle<Framebuffer> get(Identifier id) {
                if (id.equals(OUT)) {
                    return out;
                }
                return id.equals(FULL) || id.equals(PostEffectProcessor.MAIN) ? full : null;
            }
        });
        graph.run(PostPool.POOL);
        backdrop.copy(blurTarget.getColorAttachment(), sw, sh);
        capturedAt = now;
        fresh = true;
    }

    /** Стекло доступно только со свежим размытым кадром этого кадра. */
    public static boolean ready() {
        return fresh && backdrop != null;
    }

    /** Координаты и радиус — в настоящих пикселях экрана. Параметры шейдеру передаются через цвет вершин. */
    public static void draw(DrawContext c, int x, int y, int w, int h, int radius, float light, float opacity) {
        // Альфа вершины свободна: передаёт шейдеру фазу блика (цикл 8 секунд).
        int phase = 1 + (int) (System.currentTimeMillis() % 8_000L * 254 / 8_000L);
        int color = phase << 24 | Math.min(255, radius) << 16 | (int) (light * 255) << 8 | (int) (opacity * 255);
        c.drawTexture(PIPELINE, ID, x, y, 0f, 0f, w, h, 1, 1, 1, 1, color);
    }
}
