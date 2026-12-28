package me.armorhud;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.RotationAxis;

/** Анимации меча, кирки и топора: плавные удары без качания в покое. */
public class ToolAnim {
    public static final String[] KINDS = {"Меч", "Кирка", "Топор"};
    public static final String[] SWING_NAMES = {"Обычная", "1.7 PvP", "Плавная", "Слайд", "Тычок",
        "Plus 1", "Plus 2", "Plus 3", "Plus 4", "Рубящий", "Выпад"};
    public static final int[] swing = {1, 0, 0}; // меч по умолчанию 1.7 PvP
    public static int strength = 100; // размах при ударе, %

    public static int speed = 100;   // %, выше 100 удар заканчивается быстрее
    public static int curve = 100;   // %, меньше резче старт, больше мягче
    public static int lunge = 100;   // %, выпад вперёд
    public static int twist = 0;     // градусы доворота при ударе

    private static float shape(float s) {
        float k = Math.min(1f, s * speed / 100f);
        return (float) Math.pow(k, curve / 100.0);
    }

    private static MatrixStack m;
    private static int side; // -1 для левой руки

    /** 0 меч, 1 кирка, 2 топор, -1 другой предмет. */
    public static int kind(ItemStack item) {
        if (item.isIn(ItemTags.SWORDS)) return 0;
        if (item.isIn(ItemTags.PICKAXES)) return 1;
        if (item.isIn(ItemTags.AXES)) return 2;
        return -1;
    }

    /** Убирает обычный взмах игры (сдвиг и поворот), чтобы свой стиль был чистым. */
    public static void cancelVanilla(MatrixStack matrices, int kind, float s, boolean leftHand) {
        if (s <= 0 || swing[kind] <= 1) { // при s = 0 обычный взмах ничего не меняет
            return;
        }
        m = matrices;
        side = leftHand ? -1 : 1;
        double f = Math.sin(s * s * Math.PI), root = Math.sqrt(s) * Math.PI, g = Math.sin(root);
        // Сначала поворот (в обратном порядке), потом сдвиг.
        ry(45);
        rx(80 * g);
        rz(20 * g);
        ry(-45 + 20 * f);
        move((float) (0.4 * g), (float) (-0.2 * Math.sin(root * 2)), (float) (0.2 * Math.sin(s * Math.PI)));
    }

    private static final float[] shown = new float[2];
    private static final long[] shownAt = new long[2];

    /** Короткие прямые удары. «Обычная» и «1.7 PvP» используют взмах самой игры. */
    public static void apply(MatrixStack matrices, int kind, float s, boolean leftHand) {
        int choice = swing[kind];
        if (choice <= 1) {
            return;
        }
        m = matrices;
        side = leftHand ? -1 : 1;
        s = shape(s);
        double wave = Math.sin(Math.sqrt(s) * Math.PI);
        move(0f, 0f, (float) (-0.15 * wave * (lunge - 100) / 100.0));
        rz(twist * wave);
        if (choice == 9 || choice == 10) {
            float k = (float) wave * strength / 100f;
            if (choice == 9) { move(-0.12f * k, 0.08f * k, -0.1f * k); rx(-70 * k); rz(25 * k); }
            else { move(-0.18f * k, 0.02f * k, -0.35f * k * lunge / 100f); rx(-30 * k); ry(15 * k); }
            return;
        }
        if (choice >= 5) {
            plus(choice - 4, s);
            return;
        }
        int hand = leftHand ? 1 : 0;
        float target = s > 0 ? (float) Math.sin(Math.sqrt(s) * Math.PI) : 0f;
        long now = System.nanoTime();
        double seconds = (now - shownAt[hand]) / 1_000_000_000.0;
        shownAt[hand] = now;
        // При частых кликах удар не перескакивает, а перетекает.
        shown[hand] = seconds > 0.2 ? target
            : shown[hand] + (target - shown[hand]) * (float) (1 - Math.exp(-seconds * 35));
        float a = shown[hand] * strength / 100f;
        switch (choice) {
            case 2 -> { move(-0.1f * a, -0.02f * a, -0.06f * a); rx(-45 * a); rz(10 * a); }
            case 3 -> { move(-0.2f * a, 0, -0.05f * a); rx(-20 * a); }
            case 4 -> { move(-0.06f * a, 0.03f * a, -0.25f * a); rx(-15 * a); }
            default -> { }
        }
    }

    /** Четыре режима из мода Swing Animation Plus (donyka, лицензия CC0). */
    private static void plus(int mode, float s) {
        double f = Math.sin(Math.sqrt(s) * Math.PI), g = Math.sin(s * Math.PI);
        double power = Math.max(20, Math.min(75, 20 + (strength - 100) * 0.55));
        switch (mode) {
            case 1 -> { ry(45 - 20 * g); rz(-20 * f); rx(-80 * f); ry(-45); }
            case 2 -> { rx(50); ry(-60); rz(110 + power * f); }
            case 3 -> { rx(50); ry(-30 * (1 - f) - 30 + (power - 20) * f); rz(110); }
            case 4 -> { ry(90); rz(-30); rx(-90 - power * g + 10); }
            default -> { }
        }
    }

    private static void rx(double deg) { m.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float) deg)); }
    private static void ry(double deg) { m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) deg * side)); }
    private static void rz(double deg) { m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) deg * side)); }
    private static void move(float x, float y, float z) { m.translate(x * side, y, z); }
}
