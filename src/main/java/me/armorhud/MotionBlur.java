package me.armorhud;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import me.armorhud.mixin.PostPassAccessor;
import me.armorhud.mixin.PostProcessorAccessor;
import me.armorhud.render.AnimationEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryStack;

/** Размытие в движении: текущий кадр смешивается с прошлым. HUD остаётся чётким. */
public class MotionBlur {
    public static boolean enabled = false;
    public static int percent = 20; // доля прошлого кадра, 10..40

    /**
     * Один эффект на все силы размытия: буфер прошлого кадра принадлежит эффекту,
     * и переключение между разными эффектами подмешивало бы очень старый кадр.
     */
    private static final Identifier ID = Identifier.of("armorhud", "motion");
    private static GpuBuffer buffer;
    private static PostEffectProcessor bound;
    private static float written = -1f;
    private static long lastFrame = -1;
    private static boolean crashed;

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || crashed || Ultra.enabled || client.world == null || client.currentScreen != null) {
            return;
        }
        try {
            PostEffectProcessor effect = client.getShaderLoader().loadPostEffect(ID, DefaultFramebufferSet.MAIN_ONLY);
            if (effect == null) {
                return;
            }
            // Заданная доля рассчитана на 100 FPS; выше FPS — больше доля, но не дальше 40%.
            double share = Math.pow(percent / 100.0, 100.0 / Math.max(30, client.getCurrentFps()));
            float keep = Math.max(1, Math.min(8, (int) Math.round(share * 20))) * 0.05f;
            long frame = AnimationEngine.frameId();
            // После меню, паузы или смены мира в буфере лежит старый кадр: один раз берём только новый.
            if (effect != bound || frame != lastFrame + 1) {
                keep = 0f;
            }
            lastFrame = frame;
            upload(effect, keep);
            effect.render(client.getFramebuffer(), PostPool.POOL);
        } catch (RuntimeException e) {
            crashed = true; // эффект выключается, игра продолжает работать
            e.printStackTrace();
        }
    }

    /** Uniform пишется в видеопамять только когда значение изменилось. */
    private static void upload(PostEffectProcessor effect, float keep) {
        var device = RenderSystem.getDevice();
        if (bound != effect) {
            buffer = device.createBuffer(() -> "armorhud motion blur",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16);
            var pass = ((PostProcessorAccessor) effect).armorhud$passes().get(0);
            GpuBuffer old = ((PostPassAccessor) pass).armorhud$uniforms().put("MotionConfig", buffer);
            if (old != null) {
                old.close();
            }
            bound = effect;
            written = -1f;
        }
        if (keep == written) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer data = stack.calloc(16);
            data.putFloat(0, keep);
            device.createCommandEncoder().writeToBuffer(buffer.slice(), data);
        }
        written = keep;
    }
}
