package me.armorhud;

import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Светящиеся кубики вокруг игрока и круг под ногами. */
public class Ambient {
    public static boolean cubes = false;
    public static boolean circle = false;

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
            DrawStyle style = DrawStyle.filled(alpha << 24 | rgb);
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
                GizmoDrawing.quad(ground(feet, from, a), ground(feet, from, b),
                    ground(feet, to, b), ground(feet, to, a), style);
            }
        }
    }

    private static Vec3d ground(Vec3d feet, double radius, double angle) {
        return feet.add(Math.cos(angle) * radius, 0.02, Math.sin(angle) * radius);
    }

    /** Белый кубик, повёрнутый вокруг вертикали и слегка наклонённый. */
    private static void cube(Vec3d c, double h, double yaw, double tilt) {
        if (h < 0.005) {
            return;
        }
        Vec3d[] p = new Vec3d[8];
        for (int i = 0; i < 8; i++) {
            double x = (i & 1) == 0 ? -h : h, y = (i & 2) == 0 ? -h : h, z = (i & 4) == 0 ? -h : h;
            double y2 = y * Math.cos(tilt) - z * Math.sin(tilt), z2 = y * Math.sin(tilt) + z * Math.cos(tilt);
            p[i] = c.add(x * Math.cos(yaw) - z2 * Math.sin(yaw), y2, x * Math.sin(yaw) + z2 * Math.cos(yaw));
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        for (int[] f : faces) {
            Solid.quad(p[f[0]], p[f[1]], p[f[2]], p[f[3]], 0xFFFFFF, 1f);
        }
    }
}
