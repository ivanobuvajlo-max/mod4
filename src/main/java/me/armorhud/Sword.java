package me.armorhud;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Положение, поворот и размер меча в руке (от первого лица). */
public class Sword {
    public static boolean enabled = true;
    public static int x = 0, y = 0, z = 0;          // шаг 0.05 блока
    public static int size = 100;                   // проценты
    public static int rotX = 0, rotY = 0, rotZ = 0; // градусы

    public static final String[] POSE_NAMES = {"Обычная", "Низкая", "Боком", "Вперёд"};
    // x, y, z, rotX, rotY, rotZ
    private static final int[][] POSES = {
        {0, 0, 0, 0, 0, 0}, {1, -4, 0, 0, 0, 0}, {-2, -2, 0, 0, 45, -30}, {0, -1, -3, -40, 0, 0}
    };
    private static int pose = 0;

    public static String poseName() {
        return POSE_NAMES[pose];
    }

    public static void pose(int direction) {
        pose = Math.floorMod(pose + direction, POSES.length);
        int[] p = POSES[pose];
        x = p[0];
        y = p[1];
        z = p[2];
        rotX = p[3];
        rotY = p[4];
        rotZ = p[5];
    }

    public static void apply(MatrixStack matrices) {
        matrices.translate(x * 0.05f, y * 0.05f, z * 0.05f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rotX));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotY));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
        float scale = size / 100f;
        matrices.scale(scale, scale, scale);
    }

    public static void reset() {
        x = y = z = 0;
        rotX = rotY = rotZ = 0;
        size = 100;
    }
}
