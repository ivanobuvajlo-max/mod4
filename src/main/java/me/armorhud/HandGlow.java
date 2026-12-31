package me.armorhud;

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

    /** Вызывается перед отрисовкой меча: след повторяет ванильное положение меча в руке. */
    public static void sword(MatrixStack matrices, OrderedRenderCommandQueue queue, boolean leftArm) {
        float side = leftArm ? -1f : 1f;
        matrices.push();
        matrices.translate(side * 1.13f / 16f, 3.2f / 16f, 1.13f / 16f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -90f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 25f));
        matrices.scale(0.68f, 0.68f, 0.68f);
        matrices.translate(-0.5f, -0.5f, -0.5f);
        SwordTrail.add(matrices, queue, leftArm);
        matrices.pop();
    }

    /** Контур пустой руки от первого лица. */
    public static void arm(MatrixStack matrices, OrderedRenderCommandQueue queue, Arm arm) {
        if (!enabled || Ultra.enabled) {
            return;
        }
        boolean right = arm == Arm.RIGHT;
        matrices.push();
        // Опорная точка и наклон руки, как в ванильной модели.
        matrices.translate((right ? -5f : 5f) / 16f, 2f / 16f, 0f);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(right ? 0.1f : -0.1f));
        WeaponGlow.armBox(matrices, queue, right ? 4 : 5, right ? -3f : -1f, right ? 1f : 3f);
        matrices.pop();
    }

    /** matrices уже стоят в опорной точке руки. */
    public static void thirdPersonArm(MatrixStack matrices, OrderedRenderCommandQueue queue, Arm arm) {
        if (enabled && !Ultra.enabled) {
            boolean right = arm == Arm.RIGHT;
            WeaponGlow.armBox(matrices, queue, right ? 6 : 7, right ? -3f : -1f, right ? 1f : 3f);
        }
    }
}
