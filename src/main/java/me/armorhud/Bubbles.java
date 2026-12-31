package me.armorhud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.Vec3d;

/** Эффект вокруг цели при ударе: несколько стилей с плавным расширением. */
public class Bubbles {
    public static final String[] STYLES = {"Выкл", "Сфера", "Орбиты", "Вспышка", "Волна", "Спираль", "Сердечки"};

    public static int style = 0;
    public static int size = 100;

    private static final long LIFE = 650;

    private record Bubble(Vec3d center, long start, int style) {}

    private static final List<Bubble> LIST = new ArrayList<>();

    public static void add(Vec3d center) {
        if (style != 0) {
            if (LIST.size() >= 8) {
                LIST.remove(0);
            }
            LIST.add(new Bubble(center, System.currentTimeMillis(), style));
        }
    }

    public static void clear() {
        LIST.clear();
    }

    /** Отблески вспышек на земле для DynamicLight. */
    static void lights() {
        long now = System.currentTimeMillis();
        int rgb = HitParticles.color() & 0xFFFFFF;
        for (int i = 0; i < LIST.size(); i++) {
            Bubble bubble = LIST.get(i);
            float t = (now - bubble.start()) / (float) LIFE;
            if (t < 1f) {
                Vec3d c = bubble.center();
                double grow = 1 - Math.pow(1 - t, 3);
                DynamicLight.spot(c.x, c.y, c.z, (1.2 + 1.6 * grow) * size / 100.0, rgb, 0.45 * (1 - t * t));
            }
        }
    }

    public static void render() {
        long now = System.currentTimeMillis();
        LIST.removeIf(bubble -> now - bubble.start() > LIFE);

        for (int index = 0; index < LIST.size(); index++) {
            Bubble bubble = LIST.get(index);
            float t = (now - bubble.start()) / (float) LIFE;
            // Быстрый старт и мягкое замедление.
            double grow = 1 - Math.pow(1 - t, 3);
            double radius = (0.2 + 0.95 * grow) * size / 100.0;
            float alpha = 1f - t * t;
            Vec3d c = bubble.center();
            int rgb = HitParticles.color();

            switch (bubble.style()) {
                case 1 -> sphere(c, radius, t, rgb, alpha);
                case 2 -> orbits(c, radius, t, rgb, alpha);
                case 3 -> burst(c, radius, rgb, alpha);
                case 4 -> {
                    ring(c.x, c.y, c.z, radius * 1.5, 0, 0, rgb, alpha, 6f);
                    ring(c.x, c.y, c.z, radius * 1.1, 0, 0, 0xFFFFFF, alpha * 0.7f, 3f);
                }
                case 5 -> spiral(c, radius, t, rgb, alpha);
                case 6 -> hearts(c, radius, t, rgb, alpha);
                default -> {
                }
            }
        }
    }

    private static final double[] RING_COS = new double[37], RING_SIN = new double[37];
    private static final double[] BURST = new double[26 * 3];
    private static final double[] HEART_X = new double[21], HEART_Y = new double[21];

    static {
        for (int i = 0; i <= 36; i++) {
            RING_COS[i] = Math.cos(Math.PI * 2 * i / 36);
            RING_SIN[i] = Math.sin(Math.PI * 2 * i / 36);
        }
        // Точки равномерно по сфере (золотой угол).
        for (int i = 0; i < 26; i++) {
            double y = 1 - 2 * (i + 0.5) / 26;
            double flat = Math.sqrt(1 - y * y);
            BURST[i * 3] = Math.cos(i * 2.39996) * flat;
            BURST[i * 3 + 1] = y;
            BURST[i * 3 + 2] = Math.sin(i * 2.39996) * flat;
        }
        for (int i = 0; i <= 20; i++) {
            double a = Math.PI * 2 * i / 20;
            HEART_X[i] = 16 * Math.pow(Math.sin(a), 3) * 0.008;
            HEART_Y[i] = (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) * 0.008;
        }
    }

    /** Кольцо с наклоном tilt и поворотом turn вокруг точки (cx, cy, cz). */
    private static void ring(double cx, double cy, double cz, double radius, double tilt, double turn,
            int rgb, float alpha, float width) {
        double tc = Math.cos(tilt), ts = Math.sin(tilt), uc = Math.cos(turn), us = Math.sin(turn);
        double px = 0, py = 0, pz = 0;
        for (int i = 0; i <= 36; i++) {
            double x = RING_COS[i] * radius;
            double z = RING_SIN[i] * radius;
            double ny = cy + z * ts;
            z *= tc;
            double nx = cx + x * uc - z * us, nz = cz + x * us + z * uc;
            if (i > 0) {
                Lines.line(px, py, pz, nx, ny, nz, rgb, alpha, width);
            }
            px = nx;
            py = ny;
            pz = nz;
        }
    }

    private static void sphere(Vec3d c, double radius, float t, int rgb, float alpha) {
        for (int i = 0; i < 5; i++) {
            ring(c.x, c.y, c.z, radius, Math.PI / 2, i * Math.PI / 5 + t * 1.5, rgb, alpha * 0.7f, 2.5f);
        }
        for (int i = -1; i <= 1; i++) {
            ring(c.x, c.y + radius * i * 0.55, c.z, radius * (i == 0 ? 1 : 0.83), 0, 0, rgb, alpha, 3f);
        }
    }

    private static void orbits(Vec3d c, double radius, float t, int rgb, float alpha) {
        ring(c.x, c.y, c.z, radius, 0.9, t * 6, rgb, alpha, 4f);
        ring(c.x, c.y, c.z, radius, -0.9, -t * 6, rgb, alpha, 4f);
        ring(c.x, c.y, c.z, radius * 0.75, 1.4, t * 4 + 1, 0xFFFFFF, alpha * 0.8f, 2f);
    }

    private static void burst(Vec3d c, double radius, int rgb, float alpha) {
        double in = radius * 0.55, out = radius * 1.25;
        for (int i = 0; i < 26; i++) {
            double x = BURST[i * 3], y = BURST[i * 3 + 1], z = BURST[i * 3 + 2];
            Lines.line(c.x + x * in, c.y + y * in, c.z + z * in, c.x + x * out, c.y + y * out, c.z + z * out,
                i % 3 == 0 ? 0xFFFFFF : rgb, alpha, 3.5f);
        }
    }

    private static void spiral(Vec3d c, double radius, float t, int rgb, float alpha) {
        for (int strand = 0; strand < 2; strand++) {
            double px = 0, py = 0, pz = 0;
            for (int i = 0; i <= 48; i++) {
                double part = i / 48.0;
                double a = part * Math.PI * 4 + t * 7 + strand * Math.PI;
                double r = radius * (0.35 + 0.65 * Math.sin(Math.PI * part));
                double x = c.x + Math.cos(a) * r, y = c.y + (part - 0.5) * 2 * radius, z = c.z + Math.sin(a) * r;
                if (i > 0) {
                    Lines.line(px, py, pz, x, y, z, strand == 0 ? rgb : 0xFFFFFF, alpha, 3.5f);
                }
                px = x;
                py = y;
                pz = z;
            }
        }
    }

    private static void hearts(Vec3d c, double radius, float t, int rgb, float alpha) {
        for (int n = 0; n < 6; n++) {
            double around = Math.PI * 2 * n / 6 + t * 1.5;
            double cx = c.x + Math.cos(around) * radius, cy = c.y + t * 0.7 + 0.12 * (n % 2),
                cz = c.z + Math.sin(around) * radius;
            // Сердечко повёрнуто по касательной к кругу.
            double ax = -Math.sin(around), az = Math.cos(around);
            for (int i = 1; i <= 20; i++) {
                Lines.line(cx + ax * HEART_X[i - 1], cy + HEART_Y[i - 1], cz + az * HEART_X[i - 1],
                    cx + ax * HEART_X[i], cy + HEART_Y[i], cz + az * HEART_X[i], rgb, alpha, 3f);
            }
        }
    }
}
