package me.armorhud;

import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Закрашенные поверхности в мире: общая кисть для нимба, шляпы, неба и пыли. */
public class Solid {
    static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int rgb, float alpha) {
        int al = (int) (Math.max(0f, Math.min(1f, alpha)) * 255);
        if (al < 4 || Glow.hidden(a, b) && Glow.hidden(c, d)) {
            return;
        }
        DrawStyle style = DrawStyle.filled(CombatFocus.apply(al << 24 | rgb));
        GizmoDrawing.quad(a, b, c, d, style);
        GizmoDrawing.quad(d, c, b, a, style); // видно с обеих сторон
        Glow.halo(a, b, c, d, rgb, al / 255f);
    }

    // Грани шляпы и нимба копятся в одном переиспользуемом массиве и уходят одним вызовом.
    private static final DecorMesh MESH = new DecorMesh();
    private static RenderLayer layer;

    /** Грань из четырёх точек массива p (по три числа на точку): без Vec3d и объектов гизмо. */
    static void face(double[] p, int a, int b, int c, int d, int rgb, float alpha) {
        int al = (int) (Math.max(0f, Math.min(1f, alpha)) * 255);
        a *= 3;
        b *= 3;
        c *= 3;
        d *= 3;
        if (al < 4 || Glow.hidden(p[a], p[a + 1], p[a + 2], p[b], p[b + 1], p[b + 2])
                && Glow.hidden(p[c], p[c + 1], p[c + 2], p[d], p[d + 1], p[d + 2])) {
            return;
        }
        int argb = CombatFocus.apply(al << 24 | rgb);
        put(p, a, argb);
        put(p, b, argb);
        put(p, c, argb);
        put(p, d, argb);
        Glow.halo(p[a], p[a + 1], p[a + 2], p[b], p[b + 1], p[b + 2],
            p[c], p[c + 1], p[c + 2], p[d], p[d + 1], p[d + 2], rgb, al / 255f);
    }

    private static void put(double[] p, int i, int argb) {
        MESH.vertex((float) (p[i] - Glow.eyeX()), (float) (p[i + 1] - Glow.eyeY()),
            (float) (p[i + 2] - Glow.eyeZ()), 0f, 0f, argb);
    }

    /** Начало кадра. */
    static void clear() {
        MESH.clear();
    }

    /** Рисует накопленные грани. Слой без отсечения граней: видно с обеих сторон. */
    static void flush() {
        if (MESH.size == 0) {
            return;
        }
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
        for (int i = 0; i < MESH.size; i += DecorMesh.STRIDE) {
            int c = Float.floatToRawIntBits(MESH.data[i + 5]);
            buffer.vertex(MESH.data[i], MESH.data[i + 1], MESH.data[i + 2])
                .color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24)
                .texture(0f, 0f)
                .overlay(0, 10)
                .light(240, 240)
                .normal(0f, 1f, 0f);
        }
        if (layer == null) {
            layer = RenderLayers.entityTranslucentEmissive(Identifier.of("armorhud", "textures/fx/white.png"));
        }
        layer.draw(buffer.end());
        MESH.clear();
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
