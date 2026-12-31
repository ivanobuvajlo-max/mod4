package me.armorhud.core.motion;

import me.armorhud.core.FrameContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

/**
 * Спутник игрока на пружине с затуханием: a = (цель − положение)·k − скорость·c.
 * Цель — ноги игрока в текущем кадре (интерполяция по tickDelta) плюс парение.
 * Состояние хранится в примитивных полях: за кадр не создаётся ни одного объекта.
 */
public final class SpringPetPhysics {
    /** Инерция, проценты 20..100: чем выше, тем мягче пружина и тем дольше спутник догоняет. */
    public static int inertia = 60;

    private static final double SUBSTEP = 1.0 / 120.0;
    private static final double MAX_FRAME = 0.1;
    private static final double TELEPORT_SQ = 36.0;
    private static final double HOVER_AMP = 0.10;
    private static final double HOVER_SPEED = 1.4;
    private static final double MAX_ROLL = 0.22;
    private static final double TURN_RATE = 6.0;

    private static boolean active;
    private static double px, py, pz;
    private static double vx, vy, vz;
    private static double yaw;
    private static double roll;

    private SpringPetPhysics() {
    }

    /** Вызывается один раз за кадр из VisualCore (START_MAIN), после FrameContext.update. */
    public static void update(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || player.isInvisible() || player.isSpectator()) {
            reset();
            return;
        }
        float delta = FrameContext.tickDelta();
        double bodyYaw = Math.toRadians(MathHelper.lerpAngleDegrees(delta, player.lastBodyYaw, player.bodyYaw));
        double tx = MathHelper.lerp(delta, player.lastRenderX, player.getX());
        double ty = MathHelper.lerp(delta, player.lastRenderY, player.getY())
            + Math.sin(FrameContext.timeSeconds() * HOVER_SPEED) * HOVER_AMP;
        double tz = MathHelper.lerp(delta, player.lastRenderZ, player.getZ());

        double dx = tx - px, dy = ty - py, dz = tz - pz;
        if (!active || dx * dx + dy * dy + dz * dz > TELEPORT_SQ) {
            // Первый кадр или телепорт: не тянем спутника через мир.
            active = true;
            px = tx;
            py = ty;
            pz = tz;
            vx = vy = vz = 0.0;
            yaw = bodyYaw;
            roll = 0.0;
            return;
        }

        double looseness = Math.max(0.2, Math.min(1.0, inertia / 100.0));
        double k = 48.0 * (1.25 - looseness);
        double c = 2.0 * 0.7 * Math.sqrt(k);
        double frame = FrameContext.deltaSeconds();
        double left = Math.min(frame, MAX_FRAME);
        while (left > 1e-9) {
            double h = Math.min(SUBSTEP, left);
            vx += ((tx - px) * k - vx * c) * h;
            vy += ((ty - py) * k - vy * c) * h;
            vz += ((tz - pz) * k - vz * c) * h;
            px += vx * h;
            py += vy * h;
            pz += vz * h;
            left -= h;
        }

        double blend = 1.0 - Math.exp(-TURN_RATE * frame);
        double horizontal = Math.hypot(vx, vz);
        double targetYaw = horizontal > 0.05 ? Math.atan2(vx, vz) : bodyYaw;
        double diff = Math.atan2(Math.sin(targetYaw - yaw), Math.cos(targetYaw - yaw));
        yaw += diff * blend;

        double lateral = vx * Math.cos(yaw) - vz * Math.sin(yaw);
        double targetRoll = MathHelper.clamp(-lateral * 0.25, -MAX_ROLL, MAX_ROLL);
        roll += (targetRoll - roll) * blend;
    }

    /** Сбрасывает состояние: при выходе из мира и при отключении. */
    public static void reset() {
        active = false;
        vx = vy = vz = 0.0;
    }

    public static boolean active() {
        return active;
    }

    public static double x() {
        return px;
    }

    public static double y() {
        return py;
    }

    public static double z() {
        return pz;
    }

    public static double yaw() {
        return yaw;
    }

    public static double roll() {
        return roll;
    }
}
