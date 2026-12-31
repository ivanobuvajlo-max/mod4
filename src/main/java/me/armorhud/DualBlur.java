package me.armorhud;

import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.FrameGraphBuilder;
import net.minecraft.client.util.Handle;
import net.minecraft.util.Identifier;

/**
 * Замена штатного размытия меню, инвентаря и паузы: Dual Kawase в 1/4 разрешения
 * (проход вниз и проход вверх). Маленький буфер пересчитывается не чаще 60 раз в секунду,
 * в остальных кадрах он только растягивается на экран.
 */
public final class DualBlur {
    private static final Identifier FULL = Identifier.of("armorhud", "blur_full");
    private static final Identifier SMALL = Identifier.of("armorhud", "blur_small");
    private static final Identifier PRESENT = Identifier.of("armorhud", "blur_present");
    /** Четыре силы размытия под ползунок игры «Размытие фона меню». */
    private static final Identifier[] LEVELS = {
        Identifier.of("armorhud", "dual_blur_1"), Identifier.of("armorhud", "dual_blur_2"),
        Identifier.of("armorhud", "dual_blur_3"), Identifier.of("armorhud", "dual_blur_4")};
    private static final Set<Identifier> BLUR_SET = Set.of(PostEffectProcessor.MAIN, FULL, SMALL);
    private static final Set<Identifier> PRESENT_SET = Set.of(PostEffectProcessor.MAIN, SMALL);
    private static final long PERIOD = 16_000_000L; // 60 Гц

    /** Один объект на все кадры: связывает имена целей с ручками графа. */
    private static final class Targets implements PostEffectProcessor.FramebufferSet {
        Handle<Framebuffer> main, small;

        @Override
        public void set(Identifier id, Handle<Framebuffer> handle) {
            if (id.equals(SMALL)) {
                small = handle;
            } else {
                main = handle;
            }
        }

        @Override
        public Handle<Framebuffer> get(Identifier id) {
            return id.equals(SMALL) ? small : main;
        }
    }

    private static final Targets TARGETS = new Targets();
    private static SimpleFramebuffer buffer;
    private static int width, height, level;
    private static long blurredAt;

    private DualBlur() {
    }

    public static void release() {
        if (buffer != null) {
            buffer.delete();
            buffer = null;
        }
    }

    /** true — размытие выполнено здесь; false — пусть рисует сама игра. */
    public static boolean render() {
        MinecraftClient client = MinecraftClient.getInstance();
        int strength = client.options.getMenuBackgroundBlurrinessValue();
        if (strength < 1) {
            return true;
        }
        int next = Math.min(3, strength / 3);
        PostEffectProcessor blur = client.getShaderLoader().loadPostEffect(LEVELS[next], BLUR_SET);
        PostEffectProcessor present = client.getShaderLoader().loadPostEffect(PRESENT, PRESENT_SET);
        if (blur == null || present == null) {
            return false;
        }
        Framebuffer main = client.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        int sw = Math.max(1, w / 4), sh = Math.max(1, h / 4);
        boolean stale = buffer == null || w != width || h != height || next != level;
        if (buffer == null || w != width || h != height) {
            release();
            buffer = new SimpleFramebuffer("armorhud dual blur", sw, sh, false);
            width = w;
            height = h;
        }
        long now = System.nanoTime();
        if (stale || now - blurredAt >= PERIOD) {
            run(blur, main, sw, sh);
            level = next;
            blurredAt = now;
        }
        run(present, main, w, h);
        return true;
    }

    private static void run(PostEffectProcessor effect, Framebuffer main, int w, int h) {
        FrameGraphBuilder graph = new FrameGraphBuilder();
        TARGETS.main = graph.createObjectNode("armorhud blur main", main);
        TARGETS.small = graph.createObjectNode("armorhud blur small", buffer);
        effect.render(graph, w, h, TARGETS);
        graph.run(PostPool.POOL);
        TARGETS.main = null;
        TARGETS.small = null;
    }
}
