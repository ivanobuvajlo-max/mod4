package me.armorhud.core;

import me.armorhud.mixin.CameraAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

/** Данные кадра для спутника и его ленты. Обновляется только когда они включены. */
public final class FrameContext {
    private static final long START_NANOS = System.nanoTime();

    private static Vec3d cameraPos = Vec3d.ZERO;
    private static float tickDelta;
    private static float timeSeconds;
    private static float deltaSeconds;
    private static long lastNanos = START_NANOS;

    private FrameContext() {
    }

    static void update(MinecraftClient client) {
        long now = System.nanoTime();
        deltaSeconds = Math.min(0.1f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;
        timeSeconds = (float) ((now - START_NANOS) / 1.0e9 % 3600.0);
        if (client.world == null) {
            return;
        }
        tickDelta = client.getRenderTickCounter().getTickProgress(false);
        cameraPos = ((CameraAccessor) client.gameRenderer.getCamera()).armorhud$pos();
    }

    public static float tickDelta() {
        return tickDelta;
    }

    public static float timeSeconds() {
        return timeSeconds;
    }

    public static float deltaSeconds() {
        return deltaSeconds;
    }

    public static Vec3d cameraPos() {
        return cameraPos;
    }
}
