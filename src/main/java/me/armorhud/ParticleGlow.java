package me.armorhud;

import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;

/**
 * ParticleGlow: мягкое Bloom-свечение для основных игровых частиц
 * (криты, зачарованные удары, зелья, порталы, взрывы). Интенсивность и радиус
 * настраиваются во вкладке Particles.
 */
public class ParticleGlow {
    public static boolean enabled = true;
    public static int intensity = 80; // %
    public static int radius = 2;      // 1..5

    private static final int LIMIT = 600;

    /** Кольцевой пул: старая вспышка заменяется новой, объекты не создаются. */
    private static final double[] POS = new double[LIMIT * 3];
    private static final double[] VEL = new double[LIMIT * 3];
    private static final long[] BORN = new long[LIMIT];
    private static final long[] LIFE = new long[LIMIT];
    private static final int[] RGB = new int[LIMIT];
    private static final double[] SIZE = new double[LIMIT];
    private static final double[] GRAVITY = new double[LIMIT];
    private static int next;
    private static long aliveUntil;
    private static long lastFrame = System.nanoTime();

    private static void put(double x, double y, double z, double vx, double vy, double vz, long life, int rgb,
            double size, double gravity) {
        int i = next;
        next = (next + 1) % LIMIT;
        POS[i * 3] = x;
        POS[i * 3 + 1] = y;
        POS[i * 3 + 2] = z;
        VEL[i * 3] = vx;
        VEL[i * 3 + 1] = vy;
        VEL[i * 3 + 2] = vz;
        BORN[i] = System.currentTimeMillis();
        LIFE[i] = life;
        RGB[i] = rgb;
        SIZE[i] = size;
        GRAVITY[i] = gravity;
        aliveUntil = Math.max(aliveUntil, BORN[i] + life);
    }

    /** Вызывается миксином при спавне частицы. */
    public static void spawn(ParticleType<?> type, double x, double y, double z,
            double vx, double vy, double vz) {
        if (!enabled || !Glow.on() || Polish.lite()) {
            return;
        }
        int rgb;
        double size;
        long life;
        double gravity;
        if (type == ParticleTypes.CRIT || type == ParticleTypes.ENCHANTED_HIT) {
            rgb = type == ParticleTypes.CRIT ? 0xFFF2D8 : HitParticles.color();
            size = 0.05;
            life = 450;
            gravity = 6.0;
        } else if (type == ParticleTypes.EFFECT || type == ParticleTypes.INSTANT_EFFECT
                || type == ParticleTypes.WITCH) {
            rgb = HitParticles.color();
            size = 0.06;
            life = 600;
            gravity = 0.5;
        } else if (type == ParticleTypes.PORTAL) {
            rgb = 0xB34DFF;
            size = 0.05;
            life = 500;
            gravity = -0.5;
        } else if (type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER) {
            rgb = 0xFFB347;
            size = 0.22;
            life = 550;
            gravity = 0.0;
        } else if (type == ParticleTypes.END_ROD || type == ParticleTypes.GLOW
                || type == ParticleTypes.FIREWORK) {
            rgb = 0xE8F4FF;
            size = 0.05;
            life = 700;
            gravity = 0.2;
        } else if (type == ParticleTypes.FLAME || type == ParticleTypes.TOTEM_OF_UNDYING) {
            rgb = type == ParticleTypes.FLAME ? 0xFF9A3C : 0xB8FF5A;
            size = 0.05;
            life = 600;
            gravity = 0.0;
        } else if (type == ParticleTypes.SOUL_FIRE_FLAME || type == ParticleTypes.ENCHANT) {
            rgb = 0x5AD8FF;
            size = 0.045;
            life = 600;
            gravity = 0.0;
        } else {
            return;
        }
        put(x, y, z, vx, vy, vz, life, rgb, size, gravity);
    }

    /** Свечение цветной пыли мода: цвет известен только в месте спавна. */
    static void dust(double x, double y, double z, int rgb) {
        if (!BloomFx.enabled || Polish.lite()) {
            return;
        }
        put(x, y, z, 0, 0, 0, 650, rgb & 0xFFFFFF, 0.05, 0.3);
    }

    public static void clear() {
        java.util.Arrays.fill(LIFE, 0L);
        aliveUntil = 0;
    }

    public static void render() {
        long now = System.currentTimeMillis();
        long nano = System.nanoTime();
        double dt = Math.min(0.05, (nano - lastFrame) / 1_000_000_000.0);
        lastFrame = nano;
        if (now > aliveUntil || !Glow.on()) {
            return; // светиться нечему
        }
        float power = intensity / 100f;
        double scale = 0.7 + radius * 0.35;
        double drag = Math.max(0, 1 - 1.2 * dt);
        for (int i = 0; i < LIMIT; i++) {
            if (LIFE[i] == 0 || now - BORN[i] > LIFE[i]) {
                continue;
            }
            int p = i * 3;
            VEL[p] *= drag;
            VEL[p + 1] = (VEL[p + 1] - GRAVITY[i] * dt) * drag;
            VEL[p + 2] *= drag;
            POS[p] += VEL[p] * dt;
            POS[p + 1] += VEL[p + 1] * dt;
            POS[p + 2] += VEL[p + 2] * dt;
            double age = (now - BORN[i]) / (double) LIFE[i];
            float fade = (float) (1 - age * age);
            double size = SIZE[i] * scale * (1 + age * 0.6);
            Glow.soft(POS[p], POS[p + 1], POS[p + 2], size * 2.4, (int) Math.min(255, 60 * fade * power) << 24 | RGB[i]);
            Glow.soft(POS[p], POS[p + 1], POS[p + 2], size, (int) Math.min(255, 150 * fade * power) << 24 | RGB[i]);
        }
    }
}
