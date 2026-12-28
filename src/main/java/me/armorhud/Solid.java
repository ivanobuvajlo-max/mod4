package me.armorhud;

import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Закрашенные поверхности в мире: общая кисть для нимба, шляпы, неба и пыли. */
public class Solid {
    static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int rgb, float alpha) {
        int al = (int) (Math.max(0f, Math.min(1f, alpha)) * 255);
        if (al < 4) {
            return;
        }
        DrawStyle style = DrawStyle.filled(al << 24 | rgb);
        GizmoDrawing.quad(a, b, c, d, style);
        GizmoDrawing.quad(d, c, b, a, style); // видно с обеих сторон
    }

    static int mix(int from, int to, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((from >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
        int g = (int) (((from >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
        int b = (int) ((from & 255) * (1 - t) + (to & 255) * t);
        return r << 16 | g << 8 | b;
    }

    /** Постоянное «случайное» число 0..1 для частицы с номером i. */
    static double noise(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7) * 43758.5453;
        return v - Math.floor(v);
    }
}
