package me.armorhud;

import com.mojang.blaze3d.vertex.VertexFormat;
import me.armorhud.render.ProceduralTextures;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

/**
 * Общие аддитивные примитивы для эффектов: координаты мировые, яркость идёт в RGB
 * (чёрный = прозрачный). Объектов на кадр не создаёт, кроме самих буферов.
 */
final class Fx {
    private Fx() {
    }

    private static RenderLayer solid, soft;
    private static float rightX, rightZ, upX, upY, upZ;

    static RenderLayer solid() {
        if (solid == null) {
            solid = RenderLayers.energySwirl(Identifier.of("armorhud", "textures/fx/white.png"), 0f, 0f);
        }
        return solid;
    }

    static RenderLayer soft() {
        if (soft == null) {
            soft = RenderLayers.energySwirl(ProceduralTextures.softLight(), 0f, 0f);
        }
        return soft;
    }

    static BufferBuilder begin() {
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        rightX = (float) -Math.cos(yaw);
        rightZ = (float) -Math.sin(yaw);
        upX = (float) (-Math.sin(yaw) * Math.sin(pitch));
        upY = (float) Math.cos(pitch);
        upZ = (float) (Math.cos(yaw) * Math.sin(pitch));
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
    }

    static void end(BufferBuilder b, RenderLayer layer) {
        var built = b.endNullable();
        if (built != null) {
            EffectBloom.draw(layer, built);
        }
    }

    static void v(BufferBuilder b, double x, double y, double z, float u, float v, int rgb, double k) {
        float f = CombatFocus.scale((float) Math.max(0, Math.min(1, k)));
        f = Math.max(0f, Math.min(1f, f));
        b.vertex((float) (x - Glow.eyeX()), (float) (y - Glow.eyeY()), (float) (z - Glow.eyeZ()))
            .color((int) ((rgb >> 16 & 255) * f), (int) ((rgb >> 8 & 255) * f), (int) ((rgb & 255) * f), 255)
            .texture(u, v)
            .overlay(0, 10)
            .light(240, 240)
            .normal(0f, 1f, 0f);
    }

    static void p(BufferBuilder b, double x, double y, double z, int rgb, double k) {
        v(b, x, y, z, 0.5f, 0.5f, rgb, k);
    }

    /** Квадрат лицом к камере, повёрнутый на spin. */
    static void sprite(BufferBuilder b, double x, double y, double z, double s, double spin, int rgb, double k) {
        k *= Glow.nearFade(x, y, z);
        if (k <= 0) {
            return;
        }
        double c = Math.cos(spin) * s, n = Math.sin(spin) * s;
        corner(b, x, y, z, -c + n, -n - c, 0, 1, rgb, k);
        corner(b, x, y, z, c + n, n - c, 1, 1, rgb, k);
        corner(b, x, y, z, c - n, n + c, 1, 0, rgb, k);
        corner(b, x, y, z, -c - n, -n + c, 0, 0, rgb, k);
    }

    private static void corner(BufferBuilder b, double x, double y, double z, double r, double up,
            float u, float v, int rgb, double k) {
        v(b, x + rightX * r + upX * up, y + upY * up, z + rightZ * r + upZ * up, u, v, rgb, k);
    }

    /** Точка в плоскости экрана вокруг центра. */
    static void flat(BufferBuilder b, double x, double y, double z, double r, double up, int rgb, double k) {
        corner(b, x, y, z, r, up, 0.5f, 0.5f, rgb, k);
    }

    /** Отрезок ленты лицом к камере: яркая середина, чёрные (прозрачные) края. */
    static void seg(BufferBuilder b, double x0, double y0, double z0, double x1, double y1, double z1,
            double w0, double w1, int c0, int c1, double k0, double k1) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        double ex = x0 - Glow.eyeX(), ey = y0 - Glow.eyeY(), ez = z0 - Glow.eyeZ();
        double sx = dy * ez - dz * ey, sy = dz * ex - dx * ez, sz = dx * ey - dy * ex;
        double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (len < 1.0e-6) {
            return;
        }
        sx /= len;
        sy /= len;
        sz /= len;
        for (int side = -1; side <= 1; side += 2) {
            p(b, x0, y0, z0, c0, k0);
            p(b, x0 + sx * w0 * side, y0 + sy * w0 * side, z0 + sz * w0 * side, c0, 0);
            p(b, x1 + sx * w1 * side, y1 + sy * w1 * side, z1 + sz * w1 * side, c1, 0);
            p(b, x1, y1, z1, c1, k1);
        }
    }

    /**
     * Дуга-полоса вокруг вертикальной оси: внутренний край (r0, y0, k0), внешний (r1, y1, k1).
     * Два цвета темы переливаются по кругу.
     */
    static void band(BufferBuilder b, double x, double y, double z, double r0, double y0, double k0,
            double r1, double y1, double k1, double from, double sweep, int steps, int a, int c, double flow) {
        double cos0 = Math.cos(from), sin0 = Math.sin(from);
        int rgb0 = Solid.mix(a, c, 0.5 - 0.5 * Math.cos(from + flow));
        for (int i = 1; i <= steps; i++) {
            double angle = from + sweep * i / steps;
            double cos1 = Math.cos(angle), sin1 = Math.sin(angle);
            int rgb1 = Solid.mix(a, c, 0.5 - 0.5 * Math.cos(angle + flow));
            p(b, x + cos0 * r0, y + y0, z + sin0 * r0, rgb0, k0);
            p(b, x + cos0 * r1, y + y1, z + sin0 * r1, rgb0, k1);
            p(b, x + cos1 * r1, y + y1, z + sin1 * r1, rgb1, k1);
            p(b, x + cos1 * r0, y + y0, z + sin1 * r0, rgb1, k0);
            cos0 = cos1;
            sin0 = sin1;
            rgb0 = rgb1;
        }
    }
}
