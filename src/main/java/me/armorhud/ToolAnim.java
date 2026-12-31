package me.armorhud;

import me.armorhud.render.AnimationEngine;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.RotationAxis;

/** Анимации меча, кирки и топора: плавные удары без качания в покое. */
public class ToolAnim {
    public static final String[] KINDS = {"Меч", "Кирка", "Топор"};
    public static final String[] SWING_NAMES = {"Обычная", "1.7 PvP", "Плавная", "Слайд", "Тычок",
        "Plus 1", "Plus 2", "Plus 3", "Plus 4", "Рубящий", "Выпад",
        "Разворот", "Мельница", "Диагональ", "Волна"};
    public static final String[] BLOCK_NAMES = {"Выкл", "1.7 Block", "Прыгающий"};
    public static int block = 1;
    /** Показывать свой взмах и блок на модели от третьего лица. */
    public static boolean thirdPerson = true;
    public static final int[] swing = {1, 0, 0}; // меч по умолчанию 1.7 PvP
    public static int strength = 100; // размах при ударе, %

    public static int speed = 100;   // %, выше 100 удар заканчивается быстрее
    public static int curve = 100;   // %, меньше резче старт, больше мягче
    public static int lunge = 100;   // %, выпад вперёд
    public static int twist = 0;     // градусы доворота при ударе

    public static boolean sway = true;
    public static int swayPower = 100; // %

    private static final AnimationEngine.SpringValue swayX = new AnimationEngine.SpringValue(0f, 0f, 120f, 15f);
    private static final AnimationEngine.SpringValue swayY = new AnimationEngine.SpringValue(0f, 0f, 120f, 15f);
    private static float lastYaw, lastPitch;
    private static long swayFrame;

    /** Предмет чуть отстаёт за поворотом камеры и прыжком и пружиной возвращается. */
    public static void sway(MatrixStack matrices, net.minecraft.entity.Entity player, float tickProgress) {
        if (!sway) {
            return;
        }
        if (swayFrame != AnimationEngine.frameId()) {
            // Долгий перерыв (пустая рука, F5): начинаем заново, без рывка.
            boolean fresh = AnimationEngine.frameId() - swayFrame > 5;
            swayFrame = AnimationEngine.frameId();
            float yaw = player.getYaw(tickProgress), pitch = player.getPitch(tickProgress);
            float dt = Math.max(0.001f, AnimationEngine.delta());
            if (fresh) {
                swayX.value = swayX.velocity = swayY.value = swayY.velocity = 0f;
            } else {
                float turn = net.minecraft.util.math.MathHelper.wrapDegrees(yaw - lastYaw) / dt;
                float tilt = (pitch - lastPitch) / dt;
                float jump = player.isOnGround() ? 0f : (float) player.getVelocity().y;
                swayX.target = clamp(-turn * 0.00025f);
                swayY.target = clamp(tilt * 0.00025f - jump * 0.12f);
            }
            lastYaw = yaw;
            lastPitch = pitch;
            swayX.update(dt);
            swayY.update(dt);
        }
        float k = swayPower / 100f;
        matrices.translate(swayX.value * k, swayY.value * k, 0f);
    }

    private static float clamp(float v) {
        return Math.max(-0.1f, Math.min(0.1f, v));
    }

    /** Взмах без рывка в начале и в конце: быстрый замах и мягкий возврат. */
    private static double wave(float s) {
        return Math.sin((s + AnimationEngine.easeOutCubic(s)) * 0.5 * Math.PI);
    }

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
        if (choice >= 11) {
            style(choice, timeline(kind, s));
            return;
        }
        s = shape(s);
        double wave = wave(s);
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
        float target = s > 0 ? (float) wave(s) : 0f;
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

    private static final long[] spinAt = new long[3];
    private static final boolean[] spinning = new boolean[3];

    /**
     * Свой ход времени для новых стилей: начатый взмах доигрывается до конца, поэтому
     * частые клики не обрывают оборот на середине. Общий для 1-го и 3-го лица.
     */
    public static float timeline(int kind, float s) {
        long now = System.nanoTime();
        if (spinning[kind]) {
            float t = (now - spinAt[kind]) / (320_000_000f * 100f / Math.max(100, speed));
            if (t < 1f) {
                return t;
            }
            spinning[kind] = false;
        }
        if (s > 0f && s < 0.35f) {
            spinning[kind] = true;
            spinAt[kind] = now;
            return 0.0001f;
        }
        return 0f;
    }

    private static void style(int choice, float t) {
        if (t <= 0f) {
            return;
        }
        float t2 = (float) Math.pow(t, curve / 100.0);
        float k = strength / 100f;
        float hit = (float) Math.sin(t2 * Math.PI) * k;
        move(0f, 0f, -0.15f * hit * (lunge - 100) / 100f);
        rz(twist * hit);
        switch (choice) {
            case 11 -> { move(-0.14f * hit, 0.05f * hit, -0.1f * hit); ry(360 * SwingMath.turn(t2)); }
            case 12 -> { move(-0.16f * hit, 0.08f * hit, -0.14f * hit); rx(-360 * SwingMath.turn(t2)); }
            case 13 -> {
                float c = SwingMath.cut(t2) * k;
                move(-0.3f * c, -0.08f * c, -0.12f * c);
                rz(55 * c);
                rx(-75 * c);
                ry(-20 * c);
            }
            case 14 -> {
                float w = SwingMath.wave(t2) * k;
                move(-0.18f * w, 0.1f * hit, -0.14f * hit);
                rz(42 * w);
                rx(-35 * hit);
            }
            default -> { }
        }
    }

    private static float blocking;
    private static long blockAt;

    /** 0..1: плавно растёт, пока с мечом зажата кнопка использования. Только картинка. */
    public static float blockAmount() {
        var client = net.minecraft.client.MinecraftClient.getInstance();
        var player = client.player;
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - blockAt) / 1_000_000_000f);
        blockAt = now;
        boolean held = block > 0 && player != null && client.currentScreen == null
            && client.options.useKey.isPressed() && !player.isUsingItem() && kind(player.getMainHandStack()) == 0;
        blocking += ((held ? 1f : 0f) - blocking) * (float) (1 - Math.exp(-dt * 18));
        return blocking;
    }

    /** Высота подпрыгивания для «Прыгающего» блока. */
    public static float bounce() {
        return block == 2 ? (float) Math.abs(Math.sin(System.currentTimeMillis() % 100_000 / 130.0)) : 0f;
    }

    /** Поза блока 1.7 от первого лица. */
    public static void blockPose(MatrixStack matrices, boolean leftHand) {
        float b = blockAmount();
        if (b < 0.01f) {
            return;
        }
        m = matrices;
        side = leftHand ? -1 : 1;
        float hop = bounce();
        move(-0.14f * b, (0.08f + 0.09f * hop) * b, 0.14f * b);
        rx((-102.25 + 14 * hop) * b);
        ry(13.365 * b);
        rz(78.05 * b);
    }

    /** Поворот самого меча в руке на модели (F5) для стилей с вращением. */
    public static void thirdPersonItem(MatrixStack matrices, float t, boolean leftHand) {
        int choice = swing[0];
        if (t <= 0 || choice < 11) {
            return;
        }
        m = matrices;
        side = leftHand ? -1 : 1;
        switch (choice) {
            case 11 -> ry(360 * SwingMath.turn(t));
            case 12 -> rx(-360 * SwingMath.turn(t));
            case 13 -> rz(45 * SwingMath.cut(t));
            default -> rz(40 * SwingMath.wave(t));
        }
    }

    /** Доля взмаха для модели: у новых стилей свой ход, у остальных — игровой. */
    public static float thirdPersonTime(float s) {
        return swing[0] >= 11 ? timeline(0, s) : s > 0 ? shape(s) : 0f;
    }

    private static final float[] armNow = new float[4]; // наклон, поворот, крен, вес
    private static long armAt;

    /**
     * Цель для правой руки модели {наклон, поворот, крен}; возвращает вес смешивания.
     * Значения догоняют цель плавно, чтобы повторный клик не дёргал руку.
     */
    public static float armPose(float t, float[] out) {
        long now = System.nanoTime();
        double dt = (now - armAt) / 1_000_000_000.0;
        armAt = now;
        float follow = dt > 0.2 ? 1f : (float) (1 - Math.exp(-dt * 30));
        float weight = t > 0 ? SwingMath.weight(t) : 0f;
        armNow[3] += (weight - armNow[3]) * follow;
        if (t > 0) {
            for (int axis = 0; axis < 3; axis++) {
                float goal = SwingMath.armValue(swing[0], axis, t) * (axis == 0 ? 1f : strength / 100f);
                armNow[axis] += (goal - armNow[axis]) * follow;
            }
        }
        System.arraycopy(armNow, 0, out, 0, 3);
        return armNow[3];
    }

    /** Четыре режима из мода Swing Animation Plus (donyka, лицензия CC0). */
    private static void plus(int mode, float s) {
        double f = wave(s), g = Math.sin(s * Math.PI);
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
