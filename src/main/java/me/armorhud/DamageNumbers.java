package me.armorhud;

import me.armorhud.mixin.CameraAccessor;
import me.armorhud.mixin.GameRendererFovInvoker;
import me.armorhud.render.AnimationEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Цифры урона. Клиент не знает урон удара, поэтому берётся падение здоровья цели после удара.
 * Пулы фиксированные, строки чисел кэшируются.
 */
public final class DamageNumbers {
    public static boolean enabled = true;

    private static final int WATCH = 4, LIMIT = 32;
    private static final long WAIT = 1_000, LIFE = 900;

    private static final LivingEntity[] TARGET = new LivingEntity[WATCH];
    private static final float[] HEALTH = new float[WATCH];
    private static final long[] HIT_AT = new long[WATCH];
    private static final boolean[] HIT_CRIT = new boolean[WATCH];

    private static final double[] X = new double[LIMIT], Y = new double[LIMIT], Z = new double[LIMIT];
    private static final long[] BORN = new long[LIMIT];
    private static final String[] TEXT = new String[LIMIT];
    private static final boolean[] CRIT = new boolean[LIMIT];
    private static final String[] CACHE = new String[2000]; // десятые доли урона
    private static int next, nextWatch;

    private DamageNumbers() {
    }

    private static float health(LivingEntity e) {
        return e.getHealth() + e.getAbsorptionAmount();
    }

    static void hit(LivingEntity entity, boolean crit) {
        if (!enabled) {
            return;
        }
        int slot = -1;
        for (int i = 0; i < WATCH; i++) {
            if (TARGET[i] == entity) {
                HIT_AT[i] = System.currentTimeMillis();
                HIT_CRIT[i] |= crit;
                return;
            }
            if (TARGET[i] == null) {
                slot = i;
            }
        }
        if (slot < 0) {
            slot = nextWatch;
            nextWatch = (nextWatch + 1) % WATCH;
        }
        TARGET[slot] = entity;
        HEALTH[slot] = health(entity);
        HIT_AT[slot] = System.currentTimeMillis();
        HIT_CRIT[slot] = crit;
    }

    /** Раз в тик: ждём, когда сервер пришлёт новое здоровье. */
    static void tick(MinecraftClient client) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < WATCH; i++) {
            LivingEntity e = TARGET[i];
            if (e == null) {
                continue;
            }
            if (client.world == null || e.getEntityWorld() != client.world) {
                TARGET[i] = null;
                continue;
            }
            float lost = HEALTH[i] - health(e);
            if (lost > 0.05f) {
                add(e, lost, HIT_CRIT[i]);
                TARGET[i] = null;
            } else if (now - HIT_AT[i] > WAIT || e.isRemoved()) {
                TARGET[i] = null;
            }
        }
    }

    private static void add(LivingEntity e, float damage, boolean crit) {
        int tenths = Math.max(1, Math.min(CACHE.length - 1, Math.round(damage * 10)));
        if (CACHE[tenths] == null) {
            CACHE[tenths] = tenths % 10 == 0 ? Integer.toString(tenths / 10) : tenths / 10 + "." + tenths % 10;
        }
        X[next] = e.getX() + (Math.random() - 0.5) * 0.7;
        Y[next] = e.getY() + e.getHeight() * 0.85;
        Z[next] = e.getZ() + (Math.random() - 0.5) * 0.7;
        BORN[next] = System.currentTimeMillis();
        TEXT[next] = CACHE[tenths];
        CRIT[next] = crit;
        next = (next + 1) % LIMIT;
    }

    public static void hud(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.player == null || client.world == null || client.options.hudHidden) {
            return;
        }
        long now = System.currentTimeMillis();
        var camera = client.gameRenderer.getCamera();
        Vec3d eye = ((CameraAccessor) camera).armorhud$pos();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        double focal = 0;
        for (int i = 0; i < LIMIT; i++) {
            long age = now - BORN[i];
            if (TEXT[i] == null || age > LIFE) {
                continue;
            }
            float p = age / (float) LIFE;
            double dx = X[i] - eye.x, dy = Y[i] + 0.7 * AnimationEngine.easeOutCubic(p) - eye.y, dz = Z[i] - eye.z;
            double depth = dx * fx + dy * fy + dz * fz;
            if (depth < 0.3) {
                continue;
            }
            if (focal == 0) {
                float fov = ((GameRendererFovInvoker) client.gameRenderer)
                    .armorhud$fov(camera, counter.getTickProgress(true), true);
                focal = context.getScaledWindowHeight() / 2.0 / Math.tan(Math.toRadians(fov) / 2.0);
            }
            float sx = (float) (context.getScaledWindowWidth() / 2.0
                + (dx * rx + dz * rz) / depth * focal * Polish.stretchX());
            float sy = (float) (context.getScaledWindowHeight() / 2.0
                - (dx * ux + dy * uy + dz * uz) / depth * focal * Polish.stretchY());
            int alpha = (int) (255 * Math.min(1f, (1f - p) * 2.5f));
            if (alpha < 8) {
                continue;
            }
            // Цифра «выпрыгивает» крупной и сжимается до обычного размера.
            float pop = 1f + 0.5f * (1f - AnimationEngine.easeOutCubic(Math.min(1f, age / 180f)));
            float scale = (CRIT[i] ? 1.45f : 1f) * pop;
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(sx, sy);
            context.getMatrices().scale(scale, scale);
            Txt.centered(context, Fonts.of(context), TEXT[i], 0, -4,
                alpha << 24 | (CRIT[i] ? HitSparks.critColor() : 0xFFFFFF));
            context.getMatrices().popMatrix();
        }
    }

    static void clear() {
        java.util.Arrays.fill(TARGET, null);
        java.util.Arrays.fill(TEXT, null);
    }
}
