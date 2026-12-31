package me.armorhud;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/**
 * Крылья из линий. Точка крыла задаётся двумя числами: u — от спины в сторону,
 * v — вверх. Кончик отстаёт от основания, поэтому взмах идёт волной.
 */
public class Wings {
    public static final String[] STYLES = {"Выкл", "Ангел", "Демон", "Бабочка", "Фея", "Кристалл", "Пламя",
        "Серафим", "Морфо", "Виверна", "Костяные", "Клинки", "Пиксельные",
        "Стрекоза", "Механические", "Феникс", "Щупальца", "Молнии", "Лунные"};
    public static final String[] COLOR_NAMES = {"Как тема", "Ангельский", "Радуга", "Огонь", "Лёд", "Тьма"};
    public static final String[] ANIMATIONS = {"Плавный взмах", "Быстрый трепет", "Дыхание", "Замерли"};

    public static int style = 0;
    public static int color = 0;
    public static int animation = 0;
    public static int size = 100;
    public static boolean sparks = true;
    public static boolean glow = true;

    private static double phase;
    private static long lastFrame = System.nanoTime();

    // Положение текущего кадра.
    private static Vec3d root;
    private static Vec3d right;
    private static Vec3d back;
    private static int side;
    private static double sweep;
    private static double amplitude;

    public static void render(ClientPlayerEntity player, Vec3d position, double yaw) {
        long now = System.nanoTime();
        double seconds = Math.min(0.1, (now - lastFrame) / 1_000_000_000.0);
        lastFrame = now;

        // В движении крылья машут быстрее. Фаза накапливается, поэтому без рывков.
        double moving = Math.min(1.0, player.getVelocity().horizontalLength() * 4);
        double speed = switch (animation) {
            case 1 -> 11.0;
            case 2 -> 1.6;
            case 3 -> 0.0;
            default -> 3.2;
        };
        phase += seconds * speed * (1 + moving);
        amplitude = switch (animation) {
            case 1 -> 0.22;
            case 2 -> 0.14;
            case 3 -> 0.0;
            default -> 0.38;
        };
        sweep = 0.6 + moving * 0.25;

        back = new Vec3d(Math.sin(yaw), 0, -Math.cos(yaw));
        right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        root = position.add(back.multiply(0.2));

        for (side = -1; side <= 1; side += 2) {
            switch (style) {
                case 1 -> angel();
                case 2 -> demon();
                case 3 -> butterfly();
                case 4 -> fairy();
                case 5 -> crystal();
                case 6 -> flame();
                default -> {
                    if (style >= 7) {
                        feathers();
                    }
                }
            }
        }
        if (sparks && Math.random() < seconds * 14) {
            spark(player);
        }
    }

    /** Перьевые крылья: закрашенные фигуры вместо линий. */
    private static void feathers() {
        for (FeatherWings.Quad quad : FeatherWings.mesh(style - 7, System.currentTimeMillis() % 1_000_000 / 1000.0)) {
            double[] a = quad.a();
            int colour = Glow.flow(quad.rgb(), a[0] * 0.5);
            Vec3d pa = point(a), pb = point(quad.b()), pc = point(quad.c()), pd = point(quad.d());
            GizmoDrawing.quad(pa, pb, pc, pd, DrawStyle.filled(CombatFocus.apply(colour)));
            Glow.halo(pa, pb, pc, pd, colour, (colour >>> 24) / 255f);
            // Огоньки на кончиках крыльев.
            if (glow && a[0] > 0.85 && Math.floorMod((int) (a[0] * 97 + a[1] * 53), 7) == 0) {
                Glow.add(pa, 0.022, colour | 0xFF000000);
            }
        }
    }

    private static Vec3d point(double[] p) {
        return at(p[0], p[1], p[2] * size / 100.0);
    }

    /** Переводит (u, v) в точку мира с учётом взмаха и размера. */
    private static Vec3d at(double u, double v) {
        return at(u, v, 0);
    }

    /** То же со сдвигом назад. Один Vec3d на точку вместо пяти-семи. */
    private static Vec3d at(double u, double v, double depth) {
        double scale = size / 100.0;
        double angle = sweep + amplitude * Math.sin(phase - u * 1.3);
        double lift = amplitude * 0.35 * u * Math.sin(phase - u * 1.3 - 1.2);
        double out = side * u * scale * Math.cos(angle);
        double behind = u * scale * Math.sin(angle) + depth;
        return new Vec3d(root.x + right.x * out + back.x * behind, root.y + (v + lift) * scale,
            root.z + right.z * out + back.z * behind);
    }

    private static void line(double u1, double v1, double u2, double v2, float alpha, float width) {
        Vec3d from = at(u1, v1);
        Vec3d to = at(u2, v2);
        int rgb = color((u1 + u2) / 2);
        if (glow) {
            Lines.line(from, to, rgb, alpha * 0.22f, width * 2.6f);
        }
        rgb = Glow.flow(0xFF000000 | rgb, u1 * 0.5) & 0xFFFFFF;
        Lines.line(from, to, rgb, alpha, width);
        if (glow && u2 > 0.9) {
            Glow.add(to, 0.02, 0xFF000000 | rgb);
        }
    }

    /** Цвет зависит от расстояния до спины: получается градиент. */
    private static int color(double u) {
        float t = (float) Math.max(0, Math.min(1, u / 1.3));
        return switch (color) {
            case 1 -> mix(0xFFFFFF, 0xFFD97A, t);
            case 2 -> rainbow((float) (u * 0.6 - System.currentTimeMillis() / 3000.0));
            case 3 -> mix(0xFFE45C, 0xFF2A2A, t);
            case 4 -> mix(0xFFFFFF, 0x3DB8FF, t);
            case 5 -> mix(0x8A2BE2, 0x2A0A3A, t);
            default -> mix(HitParticles.color(), 0xFFFFFF, t * 0.65f);
        };
    }

    private static int mix(int from, int to, float t) {
        int red = (int) (((from >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
        int green = (int) (((from >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
        int blue = (int) ((from & 255) * (1 - t) + (to & 255) * t);
        return red << 16 | green << 8 | blue;
    }

    private static int rainbow(float hue) {
        return java.awt.Color.HSBtoRGB(hue, 0.7f, 1f) & 0xFFFFFF;
    }

    /** Ангел: изогнутая кость и три ряда перьев разной длины. */
    private static void angel() {
        int count = 22;
        for (int i = 0; i <= count; i++) {
            double t = i / (double) count;
            double u = 0.08 + 1.2 * t;
            double v = 0.62 * Math.sin(t * Math.PI * 0.75);
            double tooth = i % 2 == 0 ? 1.0 : 0.86;
            // Длинные маховые перья, потом средние и короткие поверх них.
            line(u, v, u + 0.14 * t, v - (0.34 + 0.55 * Math.sin(t * 2.4)) * tooth, 0.55f, 5f);
            line(u, v, u + 0.07 * t, v - 0.3 * tooth, 0.8f, 5f);
            line(u, v, u + 0.03, v - 0.13, 1f, 6f);
            if (i > 0) {
                double before = (i - 1) / (double) count;
                line(0.08 + 1.2 * before, 0.62 * Math.sin(before * Math.PI * 0.75), u, v, 1f, 7f);
            }
        }
    }

    /** Демон: кости-пальцы и перепонка с вырезами между ними. */
    private static void demon() {
        double[][] tips = {{1.35, 0.35}, {1.12, -0.18}, {0.78, -0.42}, {0.42, -0.5}, {0.08, -0.28}};
        line(0.06, 0.05, 0.55, 0.62, 1f, 8f);
        line(0.55, 0.62, 0.62, 0.86, 1f, 4f); // коготь
        for (double[] tip : tips) {
            line(0.55, 0.62, tip[0], tip[1], 1f, 4f);
        }
        for (int f = 0; f < tips.length - 1; f++) {
            double[] a = tips[f];
            double[] b = tips[f + 1];
            double previousU = a[0];
            double previousV = a[1];
            for (int i = 1; i <= 8; i++) {
                double t = i / 8.0;
                double u = a[0] + (b[0] - a[0]) * t;
                double v = a[1] + (b[1] - a[1]) * t + 0.16 * Math.sin(Math.PI * t);
                line(previousU, previousV, u, v, 0.9f, 3f);
                line(0.55, 0.62, u, v, 0.22f, 5f);
                previousU = u;
                previousV = v;
            }
        }
    }

    /** Бабочка: большая верхняя и малая нижняя доли с узором. */
    private static void butterfly() {
        lobe(0.62, 0.34, 0.66, 0.44, 0.55);
        lobe(0.42, -0.34, 0.42, 0.3, -0.5);
    }

    /** Фея: по два узких прозрачных крылышка. */
    private static void fairy() {
        lobe(0.62, 0.36, 0.66, 0.17, 0.6);
        lobe(0.46, -0.2, 0.48, 0.12, -0.5);
    }

    private static void lobe(double centerU, double centerV, double a, double b, double tilt) {
        double previousU = 0;
        double previousV = 0;
        for (int i = 0; i <= 40; i++) {
            double angle = Math.PI * 2 * i / 40;
            double x = Math.cos(angle) * a;
            double y = Math.sin(angle) * b;
            double u = Math.max(0.05, centerU + x * Math.cos(tilt) - y * Math.sin(tilt));
            double v = centerV + x * Math.sin(tilt) + y * Math.cos(tilt);
            if (i > 0) {
                line(previousU, previousV, u, v, 1f, 5f);
                // Внутреннее кольцо узора.
                line(centerU + (previousU - centerU) * 0.55, centerV + (previousV - centerV) * 0.55,
                    centerU + (u - centerU) * 0.55, centerV + (v - centerV) * 0.55, 0.6f, 3f);
            }
            if (i % 3 == 0) {
                line(0.06, 0, u, v, 0.3f, 3f);
            }
            previousU = u;
            previousV = v;
        }
    }

    /** Кристалл: парящие ромбы, каждый качается в своём ритме. */
    private static void crystal() {
        double[][] shards = {{0.35, 0.3, 0.28}, {0.66, 0.52, 0.38}, {1.02, 0.66, 0.46}, {0.62, 0.02, 0.26},
            {0.95, 0.14, 0.3}, {0.4, -0.26, 0.2}};
        for (int i = 0; i < shards.length; i++) {
            double u = shards[i][0];
            double v = shards[i][1] + 0.05 * Math.sin(System.currentTimeMillis() / 420.0 + i);
            double h = shards[i][2] / 2;
            double w = h * 0.38;
            line(u - w, v, u, v + h, 1f, 4f);
            line(u, v + h, u + w, v, 1f, 4f);
            line(u + w, v, u, v - h, 1f, 4f);
            line(u, v - h, u - w, v, 1f, 4f);
            line(u, v + h, u, v - h, 0.55f, 7f);
        }
    }

    /** Пламя: языки, длина которых всё время дрожит. */
    private static void flame() {
        double time = System.currentTimeMillis() / 130.0;
        for (int i = 0; i < 18; i++) {
            double t = i / 17.0;
            double length = 0.35 + 0.95 * Math.sin(Math.PI * (0.15 + 0.75 * t))
                + 0.12 * Math.sin(time + i * 1.7);
            double angle = 1.0 - 1.75 * t;
            double previousU = 0.06;
            double previousV = 0.1 - 0.2 * t;
            for (int k = 1; k <= 4; k++) {
                double part = k / 4.0;
                double wave = 0.07 * part * Math.sin(time * 0.8 + i + k);
                double u = 0.06 + Math.cos(angle) * length * part;
                double v = 0.1 - 0.2 * t + Math.sin(angle) * length * part + wave + 0.18 * part * part;
                line(previousU, previousV, u, v, (float) (1.05 - part * 0.7), (float) (8 - k * 1.5));
                previousU = u;
                previousV = v;
            }
        }
    }

    private static void spark(ClientPlayerEntity player) {
        if (CombatFocus.active()) {
            return;
        }
        side = Math.random() < 0.5 ? -1 : 1;
        double u = 0.4 + Math.random() * 0.8;
        Vec3d point = at(u, Math.random() * 0.8 - 0.3);
        net.minecraft.client.MinecraftClient.getInstance().world.addParticleClient(new DustParticleEffect(color(u), 0.6f),
            point.x, point.y, point.z, 0, 0, 0);
        ParticleGlow.dust(point.x, point.y, point.z, color(u));
    }
}
