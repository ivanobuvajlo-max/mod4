package me.armorhud;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.RotationAxis;

/** Свечение пустой руки и меча от первого лица. */
public class HandGlow {
    public static boolean enabled = true;

    /** Осветляет цвет для ярких кромок (без альфы: такая вершина прозрачна). */
    static int lighten(int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        return (r + (255 - r) * 7 / 10) << 16 | (g + (255 - g) * 7 / 10) << 8 | (b + (255 - b) * 7 / 10);
    }

    private static double pulse() {
        return 0.8 + 0.2 * Math.sin(System.currentTimeMillis() % 1_000_000 / 400.0);
    }

    /** Вызывается перед отрисовкой меча. Повторяет ванильное положение меча в руке. */
    public static void sword(MatrixStack matrices, OrderedRenderCommandQueue queue, boolean leftArm) {
        float side = leftArm ? -1f : 1f;
        matrices.push();
        matrices.translate(side * 1.13f / 16f, 3.2f / 16f, 1.13f / 16f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -90f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 25f));
        matrices.scale(0.68f, 0.68f, 0.68f);
        matrices.translate(-0.5f, -0.5f, -0.5f);
        SwordTrail.add(matrices, queue, leftArm);
        if (!enabled) {
            matrices.pop();
            return;
        }
        int rgb = Models.pvpColor() >= 0 ? Models.pvpColor() : HitParticles.color();
        double pulse = pulse();
        double time = System.currentTimeMillis() % 1_000_000 / 1000.0;
        queue.submitCustom(matrices, RenderLayers.debugQuads(), (entry, consumer) -> {
            // Мягкие слои вдоль клинка: чем шире, тем прозрачнее.
            for (int layer = 1; layer <= 7; layer++) {
                float width = layer * 0.028f;
                int color = (int) (48 * pulse * (1 - layer / 8.0)) << 24 | rgb;
                blade(entry, consumer, 0.30f, Models.pvp > 0 ? 0.72f : 0.94f, width, color);
            }
            // Белые блики бегут от рукояти к острию.
            for (int i = 0; i < 3; i++) {
                double t = (time * 0.8 + i / 3.0) % 1.0;
                float at = (float) (0.32 + (Models.pvp > 0 ? 0.40 : 0.62) * t);
                float r = (float) (0.045 * Math.sin(Math.PI * t));
                int white = (int) (210 * Math.sin(Math.PI * t)) << 24 | 0xFFFFFF;
                vertex(entry, consumer, at - r, at, 0.57f, white);
                vertex(entry, consumer, at, at - r, 0.57f, white);
                vertex(entry, consumer, at + r, at, 0.57f, white);
                vertex(entry, consumer, at, at + r, 0.57f, white);
            }
        });
        matrices.pop();
    }

    /** Вытянутый шестиугольник вдоль диагонали текстуры (из двух четырёхугольников). */
    private static void blade(MatrixStack.Entry entry, VertexConsumer consumer, float from, float to,
            float width, int argb) {
        float w = width * 0.7f;
        vertex(entry, consumer, from - w, from - w, 0.5f, argb);
        vertex(entry, consumer, from + w, from - w, 0.5f, argb);
        vertex(entry, consumer, to + w, to - w, 0.5f, argb);
        vertex(entry, consumer, to + w, to + w, 0.5f, argb);

        vertex(entry, consumer, from - w, from - w, 0.5f, argb);
        vertex(entry, consumer, to + w, to + w, 0.5f, argb);
        vertex(entry, consumer, to - w, to + w, 0.5f, argb);
        vertex(entry, consumer, from - w, from + w, 0.5f, argb);
    }

    /** Вызывается после отрисовки пустой руки: несколько прозрачных оболочек вокруг неё. */
    public static void arm(MatrixStack matrices, OrderedRenderCommandQueue queue, Arm arm) {
        if (!enabled) {
            return;
        }
        float x0 = arm == Arm.RIGHT ? -8f : 4f;
        int rgb = HitParticles.color();
        double pulse = pulse();
        queue.submitCustom(matrices, RenderLayers.debugQuads(), (entry, consumer) -> {
            float[] grow = {0.35f, 0.9f, 1.6f};
            int[] alpha = {55, 30, 15};
            for (int i = 0; i < grow.length; i++) {
                float g = grow[i];
                box(entry, consumer, (x0 - g) / 16f, -g / 16f, (-2 - g) / 16f,
                    (x0 + 4 + g) / 16f, (12 + g) / 16f, (2 + g) / 16f,
                    (int) (alpha[i] * pulse) << 24 | rgb);
            }
        });
    }

    private static void box(MatrixStack.Entry e, VertexConsumer c, float x0, float y0, float z0,
            float x1, float y1, float z1, int argb) {
        float[][] p = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0},
            {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] faces = {{0, 3, 2, 1}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 7, 6, 2}, {0, 4, 7, 3}, {1, 2, 6, 5}};
        for (int[] face : faces) {
            for (int i : face) {
                vertex(e, c, p[i][0], p[i][1], p[i][2], argb);
            }
        }
    }

    private static void vertex(MatrixStack.Entry e, VertexConsumer c, float x, float y, float z, int argb) {
        c.vertex(e, x, y, z).color(argb);
    }
}
