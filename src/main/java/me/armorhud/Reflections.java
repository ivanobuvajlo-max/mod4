package me.armorhud;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.util.Arrays;
import me.armorhud.mixin.CameraAccessor;
import me.armorhud.mixin.PostPassAccessor;
import me.armorhud.mixin.PostProcessorAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryStack;

/** Отражения на полу: глянец, лужи или вода. Камера передаётся шейдеру каждый кадр. */
public class Reflections {
    public static final String[] NAMES = {"Выкл", "Лужи", "Вода", "Глянец"};
    public static int mode = 3;
    public static int power = 80;  // %
    public static int waves = 100; // %
    public static boolean hideSky = false;
    /** Настоящий FOV кадра с учётом бега и зума (пишет GameRendererMixin). */
    public static float fov = 70f;
    /** Интенсивность луж, капель и волн, не зависит от погоды: 1.0 — всегда видны. Шейдер берёт её из Opt.w. */
    public static float rain = 1.0f;

    private static final Identifier REFLECT = Identifier.of("armorhud", "reflect");
    private static GpuBuffer buffer;
    private static PostEffectProcessor bound;
    private static boolean failed;
    private static boolean crashed;
    private static final float[] NEXT = new float[12], SENT = new float[12];

    /** true, если шейдер не загрузился или упал: тогда отражений на экране нет. */
    static boolean broken() {
        return failed;
    }

    public static void render() {
        if (Ultra.enabled) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (mode == 0 || client.world == null || crashed) {
            return;
        }
        try {
            PostEffectProcessor effect = client.getShaderLoader().loadPostEffect(
                REFLECT, DefaultFramebufferSet.MAIN_ONLY);
            if (effect == null) {
                failed = true;
                return;
            }
            failed = false;
            upload(client, effect);
            effect.render(client.getFramebuffer(), PostPool.POOL);
        } catch (RuntimeException e) {
            failed = true;
            crashed = true; // эффект выключается, игра продолжает работать
            e.printStackTrace();
        }
    }

    private static void upload(MinecraftClient client, PostEffectProcessor effect) {
        var device = RenderSystem.getDevice();
        if (bound != effect) {
            // Подменяем неизменяемый буфер из JSON своим, в который можно писать.
            buffer = device.createBuffer(() -> "armorhud reflections",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 48);
            var pass = ((PostProcessorAccessor) effect).armorhud$passes().get(0);
            GpuBuffer old = ((PostPassAccessor) pass).armorhud$uniforms().put("ReflectConfig", buffer);
            if (old != null) {
                old.close(); // наш прошлый буфер закрывает сам старый эффект
            }
            bound = effect;
            Arrays.fill(SENT, Float.NaN); // новый буфер: записать обязательно
        }
        var camera = client.gameRenderer.getCamera();
        var eye = ((CameraAccessor) camera).armorhud$pos();
        var projection = client.gameRenderer.getBasicProjectionMatrix(fov);
        float[] v = NEXT;
        v[0] = 1f / projection.m00();
        v[1] = 1f / projection.m11();
        v[2] = (float) Math.toRadians(camera.getPitch());
        v[3] = (float) Math.toRadians(camera.getYaw());
        v[4] = (float) (eye.x % 4096);
        v[5] = (float) eye.y;
        v[6] = (float) (eye.z % 4096);
        // Глянец не анимирован: без времени буфер не меняется, пока камера неподвижна.
        v[7] = mode == 3 ? 0f : System.currentTimeMillis() % 3_600_000L / 1000f;
        v[8] = mode;
        v[9] = power / 100f;
        v[10] = waves / 100f;
        v[11] = hideSky ? -rain : rain;
        if (Arrays.equals(v, SENT)) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer data = stack.malloc(48);
            for (float value : v) {
                data.putFloat(value);
            }
            data.flip();
            device.createCommandEncoder().writeToBuffer(buffer.slice(), data);
        }
        System.arraycopy(v, 0, SENT, 0, v.length);
    }
}
