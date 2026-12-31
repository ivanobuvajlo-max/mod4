package me.armorhud.render;

/** Готовые синусы и косинусы круга. 480 делится на 24, 32 и 40 сегментов без погрешности. */
public final class CircleLut {
    public static final int SIZE = 480;
    public static final double[] COS = new double[SIZE + 1], SIN = new double[SIZE + 1];

    static {
        for (int i = 0; i <= SIZE; i++) {
            double a = Math.PI * 2 * i / SIZE;
            COS[i] = Math.cos(a);
            SIN[i] = Math.sin(a);
        }
    }

    private static final double STEPS = SIZE / (Math.PI * 2);

    public static double sin(double radians) {
        return SIN[(int) Math.floorMod((long) Math.floor(radians * STEPS + 0.5), (long) SIZE)];
    }

    public static double cos(double radians) {
        return COS[(int) Math.floorMod((long) Math.floor(radians * STEPS + 0.5), (long) SIZE)];
    }

    private CircleLut() {
    }
}
