package me.armorhud.core.trail;

import com.mojang.blaze3d.vertex.VertexFormat;
import me.armorhud.core.ThemeEngine;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

/**
 * Лента за точкой: история позиций, кубический сплайн Катмулла–Рома и полоса,
 * повёрнутая к камере. Ширина сужается от startWidth у источника до нуля на кончике.
 * Все массивы выделяются один раз в конструкторе; кадр не создаёт объектов Java,
 * кроме буфера вершин, который отдаёт сам движок.
 */
public final class SmoothRibbonTrail {
    private static final int SUBSTEPS = 6;
    private static final int MAX_SAMPLES = 96;
    private static final int MAX_POINTS = (MAX_SAMPLES - 1) * SUBSTEPS + 1;
    private static final double MIN_STEP_SQ = 0.03 * 0.03;
    private static final double TELEPORT_SQ = 16.0;

    private final RenderLayer layer;

    // История: индекс 0 — самая старая, count-1 — самая свежая.
    private final double[] hx = new double[MAX_SAMPLES];
    private final double[] hy = new double[MAX_SAMPLES];
    private final double[] hz = new double[MAX_SAMPLES];
    private final long[] ht = new long[MAX_SAMPLES];
    private int count;
    private int first; // физический индекс самой старой точки кольцевого буфера

    // Степени для затухания и ширины посчитаны заранее.
    private static final int STEPS = 256;
    private static final float[] FADE = new float[STEPS + 1];
    private static final double[] TAPER = new double[STEPS + 1];

    static {
        for (int i = 0; i <= STEPS; i++) {
            double left = 1.0 - i / (double) STEPS;
            FADE[i] = (float) Math.pow(left, 1.5);
            TAPER[i] = Math.pow(left, 1.1);
        }
    }

    // Рабочие массивы кадра: точки сплайна, возраст и края полосы.
    private final double[] sx = new double[MAX_POINTS];
    private final double[] sy = new double[MAX_POINTS];
    private final double[] sz = new double[MAX_POINTS];
    private final float[] sa = new float[MAX_POINTS];
    private final double[] lx = new double[MAX_POINTS];
    private final double[] ly = new double[MAX_POINTS];
    private final double[] lz = new double[MAX_POINTS];
    private final double[] rx = new double[MAX_POINTS];
    private final double[] ry = new double[MAX_POINTS];
    private final double[] rz = new double[MAX_POINTS];

    public SmoothRibbonTrail(Identifier texture) {
        this.layer = RenderLayers.energySwirl(texture, 0.0f, 0.0f); // создаётся один раз, не каждый кадр
    }

    public void clear() {
        count = 0;
        first = 0;
    }

    /**
     * Добавляет голову в историю и рисует ленту. Координаты мировые; камера передаётся числами.
     *
     * @param now        текущее время, мс
     * @param lengthMs   сколько мс живёт след
     * @param startWidth ширина у источника, в блоках
     * @param gain       множитель яркости
     * @param time       время для анимации градиента, секунды
     */
    public void render(double headX, double headY, double headZ, long now, long lengthMs,
            double startWidth, float gain, float time, double camX, double camY, double camZ) {
        push(headX, headY, headZ, now);
        trimOld(now, lengthMs);
        int n = count;
        if (n < 2) {
            return;
        }

        int m = (n - 1) * SUBSTEPS + 1;
        for (int seg = 0; seg < n - 1; seg++) {
            // Контрольные точки: seg-1, seg, seg+1, seg+2 (концы зажаты). Индексы истории: от свежей к старой.
            int a = hist(Math.max(0, seg - 1));
            int b = hist(seg);
            int c = hist(seg + 1);
            int d = hist(Math.min(n - 1, seg + 2));
            double ageB = ageOf(b, now, lengthMs);
            double ageC = ageOf(c, now, lengthMs);
            for (int s = 0; s < SUBSTEPS; s++) {
                double t = s / (double) SUBSTEPS;
                double t2 = t * t;
                double t3 = t2 * t;
                int idx = seg * SUBSTEPS + s;
                sx[idx] = catmull(hx[a], hx[b], hx[c], hx[d], t, t2, t3);
                sy[idx] = catmull(hy[a], hy[b], hy[c], hy[d], t, t2, t3);
                sz[idx] = catmull(hz[a], hz[b], hz[c], hz[d], t, t2, t3);
                sa[idx] = (float) (ageB + (ageC - ageB) * t);
            }
        }
        int last = hist(n - 1); // самая старая
        sx[m - 1] = hx[last];
        sy[m - 1] = hy[last];
        sz[m - 1] = hz[last];
        sa[m - 1] = (float) ageOf(last, now, lengthMs);

        // Края полосы: нормаль = tangent × toCamera, нормированная; при взгляде строго вдоль ленты — запасной вариант.
        for (int k = 0; k < m; k++) {
            int kp = Math.max(0, k - 1);
            int kn = Math.min(m - 1, k + 1);
            double tx = sx[kn] - sx[kp], ty = sy[kn] - sy[kp], tz = sz[kn] - sz[kp];
            double vx = camX - sx[k], vy = camY - sy[k], vz = camZ - sz[k];
            double nx = ty * vz - tz * vy;
            double ny = tz * vx - tx * vz;
            double nz = tx * vy - ty * vx;
            double len2 = nx * nx + ny * ny + nz * nz;
            if (len2 < 1.0e-10) {
                nx = -tz;
                ny = 0.0;
                nz = tx;
                len2 = nx * nx + nz * nz;
            }
            double inv = len2 > 0.0 ? 1.0 / Math.sqrt(len2) : 0.0;
            nx *= inv;
            ny *= inv;
            nz *= inv;
            double half = startWidth * TAPER[(int) (sa[k] * STEPS)] * 0.5;
            lx[k] = sx[k] + nx * half;
            ly[k] = sy[k] + ny * half;
            lz[k] = sz[k] + nz * half;
            rx[k] = sx[k] - nx * half;
            ry[k] = sy[k] - ny * half;
            rz[k] = sz[k] - nz * half;
        }

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
        for (int k = 0; k < m - 1; k++) {
            int rgbA = ThemeEngine.getGradientColor(sa[k], time) & 0xFFFFFF;
            int rgbB = ThemeEngine.getGradientColor(sa[k + 1], time) & 0xFFFFFF;
            float alphaA = fade(sa[k]);
            float alphaB = fade(sa[k + 1]);
            vertex(buffer, lx[k], ly[k], lz[k], camX, camY, camZ, 0.0f, 0.0f, rgbA, alphaA, gain);
            vertex(buffer, rx[k], ry[k], rz[k], camX, camY, camZ, 0.0f, 1.0f, rgbA, alphaA, gain);
            vertex(buffer, rx[k + 1], ry[k + 1], rz[k + 1], camX, camY, camZ, 1.0f, 1.0f, rgbB, alphaB, gain);
            vertex(buffer, lx[k + 1], ly[k + 1], lz[k + 1], camX, camY, camZ, 1.0f, 0.0f, rgbB, alphaB, gain);
        }
        layer.draw(buffer.end());
    }

    /** Индекс истории для контрольной точки i (0 — голова). */
    private int hist(int i) {
        return (first + count - 1 - i) % MAX_SAMPLES;
    }

    private double ageOf(int h, long now, long lengthMs) {
        double age = (now - ht[h]) / (double) lengthMs;
        return Math.max(0.0, Math.min(1.0, age));
    }

    private void push(double x, double y, double z, long now) {
        if (count > 0) {
            int newest = hist(0);
            double dx = hx[newest] - x, dy = hy[newest] - y, dz = hz[newest] - z;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 > TELEPORT_SQ) {
                clear();
            } else if (d2 < MIN_STEP_SQ) {
                return;
            }
        }
        if (count == MAX_SAMPLES) {
            dropOldest();
        }
        int at = (first + count) % MAX_SAMPLES;
        hx[at] = x;
        hy[at] = y;
        hz[at] = z;
        ht[at] = now;
        count++;
    }

    private void trimOld(long now, long lengthMs) {
        while (count > 0 && now - ht[first] > lengthMs) {
            dropOldest();
        }
    }

    private void dropOldest() {
        first = (first + 1) % MAX_SAMPLES;
        count--;
    }

    /** Катмулл–Ром: проходит через точки b и c, сглаживая повороты. */
    private static double catmull(double a, double b, double c, double d, double t, double t2, double t3) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t2 + (3 * b - a - 3 * c + d) * t3);
    }

    private static float fade(float age) {
        return FADE[(int) (Math.max(0.0f, Math.min(1.0f, age)) * STEPS)];
    }

    private static void vertex(BufferBuilder buffer, double x, double y, double z,
            double camX, double camY, double camZ, float u, float v, int rgb, float alpha, float gain) {
        float k = Math.max(0.0f, Math.min(1.0f, alpha * gain));
        buffer.vertex((float) (x - camX), (float) (y - camY), (float) (z - camZ))
            .color((int) ((rgb >> 16 & 255) * k), (int) ((rgb >> 8 & 255) * k), (int) ((rgb & 255) * k), 255)
            .texture(u, v)
            .overlay(0, 10)
            .light(240, 240)
            .normal(0.0f, 1.0f, 0.0f);
    }
}
