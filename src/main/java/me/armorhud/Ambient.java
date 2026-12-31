package me.armorhud;

import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Светящиеся кубики вокруг игрока и круг под ногами. */
public class Ambient {
    public static boolean cubes = false;
    public static boolean circle = false;
    public static boolean starDust = false;

    public static void render(Vec3d feet) {
        double time = System.currentTimeMillis() % 1_000_000 / 1000.0;
        int rgb = HitParticles.color();
        if (cubes) {
            int count = Polish.lite() ? 45 : 110;
            for (int i = 0; i < count; i++) {
                // Крупные белые кубики низко над землёй: всплывают, крутятся и тают.
                double life = (time * 0.22 + i * 0.618) % 1.0;
                double angle = i * 2.399 + time * 0.12;
                double radius = 0.8 + Math.sqrt(Solid.noise(i, 1)) * 5.0;
                double height = 0.08 + Solid.noise(i, 2) * 0.35 + life * 0.6;
                Vec3d c = feet.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
                double fade = Math.min(1.0, Math.sin(Math.PI * life) * 2.0);
                double half = (0.05 + 0.06 * Solid.noise(i, 3)) * fade;
                cube(c, half, time * 1.3 + i, i * 0.7);
                Glow.add(c, half * 1.5, (int) (95 * fade) << 24 | 0xFFFFFF);
            }
        }

        if (starDust) {
            // Deterministic bounded field: no particle objects or random allocations per frame.
            int count = Polish.lite() ? 22 : 52;
            for (int i = 0; i < count; i++) {
                double phase = (time * (0.10 + (i % 5) * 0.018) + i * 0.61803398875) % 1.0;
                double angle = i * 2.399963 + time * 0.11;
                double radius = 1.1 + Solid.noise(i, 7) * 3.8;
                double sway = Math.sin(time * 1.7 + i * 1.91) * 0.16;
                Vec3d at = feet.add(Math.cos(angle) * radius + sway, 0.25 + phase * 2.6, Math.sin(angle) * radius - sway);
                double twinkle = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(time * 4.0 + i * 2.17));
                int alpha = (int) (150 * twinkle);
                int colour = (i % 4 == 0 ? 0xD9F4FF : rgb) & 0xFFFFFF;
                Glow.add(at, 0.018 + 0.018 * twinkle, alpha << 24 | colour);
            }
        }
        if (circle) {
            double radius = 0.75 + 0.05 * Math.sin(time * 3);
            disc(feet, radius, rgb);
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 24, b = (i + 1) * Math.PI / 24;
                float light = (float) (0.55 + 0.45 * Math.sin(a * 2 - time * 4));
                Vec3d from = feet.add(Math.cos(a) * radius, 0.03, Math.sin(a) * radius);
                Vec3d to = feet.add(Math.cos(b) * radius, 0.03, Math.sin(b) * radius);
                Lines.line(from, to, rgb, light * 0.25f, 14f);
                Lines.line(from, to, rgb, light, 4f);
            }
        }
    }

    /** Мягкое пятно света на земле: ярче всего у самого круга. */
    private static void disc(Vec3d feet, double radius, int rgb) {
        int rings = Polish.lite() ? 6 : 12;
        double size = radius * 1.5;
        for (int ring = 0; ring < rings; ring++) {
            double from = size * ring / rings, to = size * (ring + 1) / rings;
            double near = Math.max(0, 1 - Math.abs((from + to) / 2 - radius) / (radius * 0.7));
            int alpha = (int) (110 * near * near);
            if (alpha < 4) {
                continue;
            }
            DrawStyle style = DrawStyle.filled(CombatFocus.apply(alpha << 24 | rgb));
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
                Vec3d p1 = ground(feet, from, a), p2 = ground(feet, from, b),
                    p3 = ground(feet, to, b), p4 = ground(feet, to, a);
                GizmoDrawing.quad(p1, p2, p3, p4, style);
                Glow.halo(p1, p2, p3, p4, rgb, alpha / 255f);
            }
        }
    }

    private static Vec3d ground(Vec3d feet, double radius, double angle) {
        return feet.add(Math.cos(angle) * radius, 0.02, Math.sin(angle) * radius);
    }

    private static final Vec3d[] CORNERS = new Vec3d[8];
    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    /** Белый кубик, повёрнутый вокруг вертикали и слегка наклонённый. */
    private static void cube(Vec3d c, double h, double yaw, double tilt) {
        if (h < 0.005) {
            return;
        }
        Vec3d[] p = CORNERS;
        for (int i = 0; i < 8; i++) {
            double x = (i & 1) == 0 ? -h : h, y = (i & 2) == 0 ? -h : h, z = (i & 4) == 0 ? -h : h;
            double y2 = y * Math.cos(tilt) - z * Math.sin(tilt), z2 = y * Math.sin(tilt) + z * Math.cos(tilt);
            p[i] = c.add(x * Math.cos(yaw) - z2 * Math.sin(yaw), y2, x * Math.sin(yaw) + z2 * Math.cos(yaw));
        }
        for (int[] f : FACES) {
            Solid.quad(p[f[0]], p[f[1]], p[f[2]], p[f[3]], 0xFFFFFF, 1f);
        }
    }
}
