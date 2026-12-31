package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** Комбо удара: пузырь в точке попадания, вспышка, осколки и толчок камеры при крите. */
public final class HitFx {
    private HitFx() {
    }

    public static boolean bubble = true;
    public static int punch = 1; // 0..3

    private static final int MAX = 8, LAT = 7, LON = 14, LIFE = 520;
    private static final double[] X = new double[MAX], Y = new double[MAX], Z = new double[MAX];
    private static final long[] BORN = new long[MAX];
    private static final boolean[] CRIT = new boolean[MAX];
    private static int next;
    private static long punchAt;

    static void hit(Entity target, int kind) {
        if (kind == HitSparks.WEAK) {
            return;
        }
        boolean crit = kind == HitSparks.CRIT;
        long now = System.currentTimeMillis();
        if (crit) {
            punchAt = now;
        }
        if (!bubble) {
            return;
        }
        Vec3d at = MinecraftClient.getInstance().crosshairTarget instanceof EntityHitResult result
            && result.getEntity() == target ? result.getPos() : target.getBoundingBox().getCenter();
        int i = next = (next + 1) % MAX;
        X[i] = at.x;
        Y[i] = at.y;
        Z[i] = at.z;
        BORN[i] = now;
        CRIT[i] = crit;
    }

    /** Короткий затухающий толчок камеры. */
    public static void punch(MatrixStack matrices) {
        long age = System.currentTimeMillis() - punchAt;
        if (punch == 0 || age > 220) {
            return;
        }
        float t = age / 220f;
        float kick = (float) (Math.pow(2, -8 * t) * Math.cos(t * 10)) * punch * 0.8f;
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-kick));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(kick * 0.6f));
    }

    /** Отблески ударов на земле для DynamicLight. */
    static void lights() {
        if (!bubble) {
            return;
        }
        long now = System.currentTimeMillis();
        for (int i = 0; i < MAX; i++) {
            long age = now - BORN[i];
            if (age < LIFE) {
                double t = age / (double) LIFE;
                DynamicLight.spot(X[i], Y[i], Z[i], (CRIT[i] ? 2.8 : 2.1) * (0.7 + 0.3 * t),
                    CRIT[i] ? HitSparks.critColor() : Theme.rgb() & 0xFFFFFF, 0.5 * (1 - t) * (1 - t));
            }
        }
    }

    static void render() {
        long now = System.currentTimeMillis();
        boolean any = false;
        for (int i = 0; i < MAX; i++) {
            any |= now - BORN[i] < LIFE;
        }
        if (!bubble || !any || Ultra.enabled) {
            return;
        }
        int a = Theme.rgb() & 0xFFFFFF;
        BufferBuilder b = Fx.begin();
        for (int i = 0; i < MAX; i++) {
            long age = now - BORN[i];
            if (age >= LIFE) {
                continue;
            }
            double t = age / (double) LIFE;
            double grow = 1 - Math.pow(2, -10 * t);
            double r = (CRIT[i] ? 0.85 : 0.55) * (0.15 + 0.85 * grow) * (1 + 0.05 * Math.sin(t * 26) * (1 - t));
            double fade = (1 - t) * (1 - t);
            int rgb = CRIT[i] ? HitSparks.critColor() : a;
            // Внешняя тонкая кромка чуть опережает основную оболочку.
            for (int lat = 0; lat < LAT; lat++) {
                for (int lon = 0; lon < LON; lon++) {
                    vertex(b, i, r * 1.14, lat, lon, 0xFFFFFF, -fade * 0.45);
                    vertex(b, i, r * 1.14, lat + 1, lon, 0xFFFFFF, -fade * 0.45);
                    vertex(b, i, r * 1.14, lat + 1, lon + 1, 0xFFFFFF, -fade * 0.45);
                    vertex(b, i, r * 1.14, lat, lon + 1, 0xFFFFFF, -fade * 0.45);
                }
            }
            for (int lat = 0; lat < LAT; lat++) {
                for (int lon = 0; lon < LON; lon++) {
                    vertex(b, i, r, lat, lon, rgb, fade);
                    vertex(b, i, r, lat + 1, lon, rgb, fade);
                    vertex(b, i, r, lat + 1, lon + 1, rgb, fade);
                    vertex(b, i, r, lat, lon + 1, rgb, fade);
                }
            }
        }
        Fx.end(b, Fx.solid());

        b = Fx.begin();
        for (int i = 0; i < MAX; i++) {
            long age = now - BORN[i];
            if (age >= LIFE) {
                continue;
            }
            double t = age / (double) LIFE;
            double flash = Math.max(0, 1 - t * 3.5);
            if (flash > 0) {
                Fx.sprite(b, X[i], Y[i], Z[i], (CRIT[i] ? 0.4 : 0.25) * (0.5 + t * 3), 0, 0xFFFFFF, flash * 0.55);
            }
            if (CRIT[i]) { // осколки по равномерной сфере, без хранения состояния
                double out = (1 - Math.pow(2, -7 * t)) * 1.3;
                for (int s = 0; s < 14; s++) {
                    double up = 1 - (s + 0.5) / 7.0, side = Math.sqrt(Math.max(0, 1 - up * up)), turn = s * 2.39996;
                    Fx.sprite(b, X[i] + Math.cos(turn) * side * out, Y[i] + up * out - t * t * 0.6,
                        Z[i] + Math.sin(turn) * side * out, 0.07 * (1 - t), 0, HitSparks.critColor(), 1 - t);
                }
            }
        }
        Fx.end(b, Fx.soft());
    }

    /** Яркость растёт к краю видимого силуэта: пузырь прозрачен в середине. */
    private static void vertex(BufferBuilder b, int i, double r, int lat, int lon, int rgb, double fade) {
        double v = Math.PI * lat / LAT - Math.PI / 2, u = Math.PI * 2 * lon / LON;
        double nx = Math.cos(v) * Math.cos(u), ny = Math.sin(v), nz = Math.cos(v) * Math.sin(u);
        double x = X[i] + nx * r, y = Y[i] + ny * r, z = Z[i] + nz * r;
        double ex = Glow.eyeX() - x, ey = Glow.eyeY() - y, ez = Glow.eyeZ() - z;
        double facing = Math.abs(nx * ex + ny * ey + nz * ez) / Math.max(1.0e-4, Math.sqrt(ex * ex + ey * ey + ez * ez));
        double rim = 1 - Math.min(1, facing);
        // Отрицательная яркость означает «только узкая кромка».
        double k = fade < 0 ? -fade * rim * rim * rim * rim : fade * (0.05 + 0.75 * rim * rim);
        Fx.p(b, x, y, z, rgb, k);
    }

    static void clear() {
        java.util.Arrays.fill(BORN, 0L);
        punchAt = 0;
    }
}
