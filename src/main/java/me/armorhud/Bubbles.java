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

    public static void render() {
        long now = System.currentTimeMillis();
        LIST.removeIf(bubble -> now - bubble.start() > LIFE);

        for (Bubble bubble : LIST) {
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
                    ring(c, radius * 1.5, 0, 0, rgb, alpha, 6f);
                    ring(c, radius * 1.1, 0, 0, 0xFFFFFF, alpha * 0.7f, 3f);
                }
                case 5 -> spiral(c, radius, t, rgb, alpha);
                case 6 -> hearts(c, radius, t, rgb, alpha);
                default -> {
                }
            }
        }
    }

    /** Кольцо с наклоном tilt и поворотом turn. */
    private static void ring(Vec3d c, double radius, double tilt, double turn, int rgb, float alpha, float width) {
        Vec3d previous = null;
        for (int i = 0; i <= 36; i++) {
            double a = Math.PI * 2 * i / 36;
            double x = Math.cos(a) * radius;
            double z = Math.sin(a) * radius;
            double y = z * Math.sin(tilt);
            z *= Math.cos(tilt);
            Vec3d next = c.add(x * Math.cos(turn) - z * Math.sin(turn), y, x * Math.sin(turn) + z * Math.cos(turn));
            if (previous != null) {
                Lines.line(previous, next, rgb, alpha, width);
            }
            previous = next;
        }
    }

    private static void sphere(Vec3d c, double radius, float t, int rgb, float alpha) {
        for (int i = 0; i < 5; i++) {
            ring(c, radius, Math.PI / 2, i * Math.PI / 5 + t * 1.5, rgb, alpha * 0.7f, 2.5f);
        }
        for (int i = -1; i <= 1; i++) {
            ring(c.add(0, radius * i * 0.55, 0), radius * (i == 0 ? 1 : 0.83), 0, 0, rgb, alpha, 3f);
        }
    }

    private static void orbits(Vec3d c, double radius, float t, int rgb, float alpha) {
        ring(c, radius, 0.9, t * 6, rgb, alpha, 4f);
        ring(c, radius, -0.9, -t * 6, rgb, alpha, 4f);
        ring(c, radius * 0.75, 1.4, t * 4 + 1, 0xFFFFFF, alpha * 0.8f, 2f);
    }

    private static void burst(Vec3d c, double radius, int rgb, float alpha) {
        // Точки равномерно по сфере (золотой угол).
        for (int i = 0; i < 26; i++) {
            double y = 1 - 2 * (i + 0.5) / 26;
            double flat = Math.sqrt(1 - y * y);
            double a = i * 2.39996;
            Vec3d direction = new Vec3d(Math.cos(a) * flat, y, Math.sin(a) * flat);
            Lines.line(c.add(direction.multiply(radius * 0.55)), c.add(direction.multiply(radius * 1.25)),
                i % 3 == 0 ? 0xFFFFFF : rgb, alpha, 3.5f);
        }
    }

    private static void spiral(Vec3d c, double radius, float t, int rgb, float alpha) {
        for (int strand = 0; strand < 2; strand++) {
            Vec3d previous = null;
            for (int i = 0; i <= 48; i++) {
                double part = i / 48.0;
                double a = part * Math.PI * 4 + t * 7 + strand * Math.PI;
                double r = radius * (0.35 + 0.65 * Math.sin(Math.PI * part));
                Vec3d next = c.add(Math.cos(a) * r, (part - 0.5) * 2 * radius, Math.sin(a) * r);
                if (previous != null) {
                    Lines.line(previous, next, strand == 0 ? rgb : 0xFFFFFF, alpha, 3.5f);
                }
                previous = next;
            }
        }
    }

    private static void hearts(Vec3d c, double radius, float t, int rgb, float alpha) {
        for (int n = 0; n < 6; n++) {
            double around = Math.PI * 2 * n / 6 + t * 1.5;
            Vec3d center = c.add(Math.cos(around) * radius, t * 0.7 + 0.12 * (n % 2), Math.sin(around) * radius);
            // Сердечко повёрнуто по касательной к кругу.
            Vec3d across = new Vec3d(-Math.sin(around), 0, Math.cos(around));
            Vec3d previous = null;
            for (int i = 0; i <= 20; i++) {
                double a = Math.PI * 2 * i / 20;
                double x = 16 * Math.pow(Math.sin(a), 3) * 0.008;
                double y = (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) * 0.008;
                Vec3d next = center.add(across.multiply(x)).add(0, y, 0);
                if (previous != null) {
                    Lines.line(previous, next, rgb, alpha, 3f);
                }
                previous = next;
            }
        }
    }
}
