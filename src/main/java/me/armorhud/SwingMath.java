package me.armorhud;

/** Кривые взмахов без зависимостей от игры. t — доля взмаха 0..1. */
public final class SwingMath {
    private SwingMath() {
    }

    private static final float[] TURN_T = {0f, 0.18f, 0.84f, 1f}, TURN_V = {0f, -0.05f, 1.035f, 1f};
    private static final float[] CUT_T = {0f, 0.2f, 0.5f, 0.72f, 1f}, CUT_V = {0f, -0.3f, 1f, 0.8f, 0f};
    private static final float[] ARM_T = {0f, 0.22f, 0.52f, 0.72f, 1f};

    /** Сглаженная кривая через ключи (Эрмит), в начале и конце скорость нулевая. */
    static float keys(float t, float[] at, float[] v) {
        if (t <= at[0]) {
            return v[0];
        }
        int last = at.length - 1;
        if (t >= at[last]) {
            return v[last];
        }
        int i = 0;
        while (t > at[i + 1]) {
            i++;
        }
        float h = at[i + 1] - at[i], u = (t - at[i]) / h;
        float m0 = i == 0 ? 0 : (v[i + 1] - v[i - 1]) / (at[i + 1] - at[i - 1]) * h;
        float m1 = i + 1 == last ? 0 : (v[i + 2] - v[i]) / (at[i + 2] - at[i]) * h;
        float u2 = u * u, u3 = u2 * u;
        return (2 * u3 - 3 * u2 + 1) * v[i] + (u3 - 2 * u2 + u) * m0 + (-2 * u3 + 3 * u2) * v[i + 1] + (u3 - u2) * m1;
    }

    static float smooth(float x) {
        float k = Math.max(0f, Math.min(1f, x));
        return k * k * (3 - 2 * k);
    }

    /** Доля полного оборота: лёгкий замах назад, разгон и мягкая посадка. */
    public static float turn(float t) {
        return keys(t, TURN_T, TURN_V);
    }

    /** Замах (меньше нуля), удар, задержка и возврат. */
    public static float cut(float t) {
        return keys(t, CUT_T, CUT_V);
    }

    public static float wave(float t) {
        return (float) (Math.sin(t * Math.PI * 2) * Math.sin(t * Math.PI));
    }

    /** Насколько поза взмаха заменяет позу игры. */
    public static float weight(float t) {
        return smooth(t / 0.18f) * smooth((1 - t) / 0.3f);
    }

    /** Ключи руки: замах, удар, доводка; значения {наклон, поворот, крен} для правой руки. */
    private static float[][] arm(float wp, float wy, float wr, float hp, float hy, float hr) {
        return new float[][] {
            {-0.5f, wp, hp, hp * 0.85f, -0.3f},
            {0f, wy, hy, hy * 1.1f, 0f},
            {0f, wr, hr, hr * 0.8f, 0f}
        };
    }

    // Номера совпадают с ToolAnim.SWING_NAMES; 0 и 1 — взмах самой игры.
    private static final float[][][] ARMS = {
        null, null,
        arm(-1.9f, 0.1f, 0f, -0.6f, -0.3f, 0f),        // Плавная
        arm(-1.35f, 0.75f, 0.1f, -1.25f, -0.8f, -0.1f), // Слайд
        arm(-0.7f, 0.15f, 0f, -1.6f, -0.15f, 0f),      // Тычок
        arm(-2.1f, 0.25f, 0.1f, -0.55f, -0.5f, -0.1f), // Plus 1
        arm(-1.2f, 0.6f, 0.3f, -1.0f, -0.65f, -0.25f), // Plus 2
        arm(-1.6f, -0.5f, -0.2f, -1.1f, 0.55f, 0.2f),  // Plus 3
        arm(-1.8f, 0.4f, -0.4f, -0.8f, -0.4f, 0.4f),   // Plus 4
        arm(-2.7f, 0f, 0f, -0.45f, -0.15f, 0f),        // Рубящий
        arm(-0.6f, 0.3f, 0f, -1.65f, -0.25f, 0f),      // Выпад
        arm(-1.2f, 0.3f, 0f, -1.45f, -0.35f, 0f),      // Разворот
        arm(-1.9f, -0.15f, 0.15f, -1.35f, -0.15f, 0.15f), // Мельница
        arm(-2.5f, 0.45f, 0.35f, -0.55f, -0.75f, -0.2f), // Диагональ
        arm(-1.3f, 0.7f, 0.25f, -1.1f, -0.7f, -0.25f)  // Волна
    };

    public static float armValue(int choice, int axis, float t) {
        return keys(t, ARM_T, ARMS[Math.max(2, Math.min(ARMS.length - 1, choice))][axis]);
    }
}
