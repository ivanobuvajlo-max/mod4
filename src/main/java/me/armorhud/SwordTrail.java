package me.armorhud;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Светящаяся дуга за клинком во время взмаха (от первого лица). */
public class SwordTrail {
    public static boolean enabled = true;

    public static final String[] STYLE_NAMES = {"Тонкий", "Широкий", "Неон", "Двойной", "Комета"};
    public static int style = 2;

    private static final long[] LIVES = {140, 180, 200, 180, 300}; // сколько живёт след, мс
    private static final float[] BASES = {0.74f, 0.46f, 0.62f, 0.48f, 0.60f}; // где начинается по клинку

    private static final int CAP = 192; // хватает на самый долгий след при 600 FPS

    /** След одной руки: кольцевой буфер точек (основание xyz, остриё xyz) и копия для отрисовки. */
    private static final class Hand implements OrderedRenderCommandQueue.Custom {
        private final float[] points = new float[CAP * 6];
        private final long[] times = new long[CAP];
        private int head, count;

        private final float[] snap = new float[CAP * 6];
        private final long[] snapTimes = new long[CAP];
        private int size, rgb, edge, look, steps;
        private long now, life;

        private final float[] from = new float[6], to = new float[6];

        @Override
        public void render(MatrixStack.Entry entry, VertexConsumer consumer) {
            for (int i = 1; i < size; i++) {
                int before = Math.max(0, i - 2) * 6, old = (i - 1) * 6;
                int young = i * 6, after = Math.min(size - 1, i + 1) * 6;
                // Пока меч почти не двигается, следа нет.
                float dx = snap[old + 3] - snap[young + 3], dy = snap[old + 4] - snap[young + 4];
                float dz = snap[old + 5] - snap[young + 5];
                float moved = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                float speed = Math.min(1f, Math.max(0f, (moved - 0.012f) * 25f));
                int a0 = alpha(now, snapTimes[i - 1], speed, life), a1 = alpha(now, snapTimes[i], speed, life);
                if (a0 < 4 && a1 < 4) {
                    continue;
                }
                System.arraycopy(snap, old, from, 0, 6);
                int a = a0;
                for (int k = 1; k <= steps; k++) {
                    float u = k / (float) steps;
                    // Сплайн Катмулла–Рома: дуга остаётся круглой даже при низком FPS.
                    for (int n = 0; n < 6; n++) {
                        to[n] = axis(snap[before + n], snap[old + n], snap[young + n], snap[after + n], u);
                    }
                    int b = Math.round(a0 + (a1 - a0) * u);
                    int c = rgb;
                    if (look == 4) { // Комета: светлая у меча, цветная в хвосте.
                        c = a0 + (a1 - a0) * u > 90 ? edge : rgb;
                    }
                    if (look == 3) { // Двойной: две полосы с просветом.
                        band(entry, consumer, 0f, 0.3f, a, b, c);
                        band(entry, consumer, 0.7f, 1f, a, b, c);
                    } else {
                        ribbon(entry, consumer, c, a, b);
                    }
                    if (look == 2) { // Неон: мягкое свечение за остриём и сердцевина.
                        band(entry, consumer, 1f, 1.3f, a / 3, b / 3, rgb);
                        band(entry, consumer, 0.55f, 0.75f, a, b, edge);
                    }
                    // Яркая тонкая кромка у самого острия.
                    band(entry, consumer, 0.9f, 1f, a, b, edge);
                    System.arraycopy(to, 0, from, 0, 6);
                    a = b;
                }
            }
        }

        /** Вся ширина следа: у основания почти прозрачно. */
        private void ribbon(MatrixStack.Entry entry, VertexConsumer consumer, int c, int a, int b) {
            vertex(entry, consumer, from, 0f, (a / 8) << 24 | c);
            vertex(entry, consumer, from, 1f, a << 24 | c);
            vertex(entry, consumer, to, 1f, b << 24 | c);
            vertex(entry, consumer, to, 0f, (b / 8) << 24 | c);
        }

        /** Полоса между долями lo и hi ширины следа (0 у основания, 1 у острия). */
        private void band(MatrixStack.Entry entry, VertexConsumer consumer, float lo, float hi, int a, int b, int c) {
            vertex(entry, consumer, from, lo, a << 24 | c);
            vertex(entry, consumer, from, hi, a << 24 | c);
            vertex(entry, consumer, to, hi, b << 24 | c);
            vertex(entry, consumer, to, lo, b << 24 | c);
        }

        private static void vertex(MatrixStack.Entry entry, VertexConsumer consumer, float[] p, float t, int argb) {
            consumer.vertex(entry, p[0] + (p[3] - p[0]) * t, p[1] + (p[4] - p[1]) * t, p[2] + (p[5] - p[2]) * t)
                .color(argb);
        }
    }

    private static final Hand RIGHT = new Hand();
    private static final Hand LEFT = new Hand();
    private static final Vector3f SCRATCH = new Vector3f();
    private static final MatrixStack IDENTITY = new MatrixStack();

    /** matrices стоит в координатах текстуры меча: клинок идёт по диагонали. */
    public static void add(MatrixStack matrices, OrderedRenderCommandQueue queue, boolean leftArm) {
        if (!enabled) {
            return;
        }
        long life = LIVES[style];
        // У PvP-мечей клинок короче, поэтому след ближе к рукояти.
        boolean shortBlade = Models.pvp > 0;
        float from0 = shortBlade ? 0.28f + (BASES[style] - 0.28f) * 0.68f : BASES[style];
        float to0 = shortBlade ? 0.73f : 0.94f;
        Hand hand = leftArm ? LEFT : RIGHT;
        long now = System.currentTimeMillis();
        while (hand.count > 0 && now - hand.times[hand.head] > life) {
            hand.head = (hand.head + 1) % CAP;
            hand.count--;
        }
        if (hand.count == CAP) {
            hand.head = (hand.head + 1) % CAP;
            hand.count--;
        }

        int slot = (hand.head + hand.count) % CAP;
        Matrix4f position = matrices.peek().getPositionMatrix();
        position.transformPosition(SCRATCH.set(from0, from0, 0.5f));
        store(hand.points, slot * 6);
        position.transformPosition(SCRATCH.set(to0, to0, 0.5f));
        store(hand.points, slot * 6 + 3);
        hand.times[slot] = now;
        hand.count++;
        if (hand.count < 2) {
            return;
        }
        for (int i = 0; i < hand.count; i++) {
            int k = (hand.head + i) % CAP;
            System.arraycopy(hand.points, k * 6, hand.snap, i * 6, 6);
            hand.snapTimes[i] = hand.times[k];
        }
        hand.size = hand.count;
        hand.now = now;
        hand.life = life;
        hand.look = style;
        boolean own = Models.pvpColor() >= 0; // у PvP-меча след в его цвете
        hand.rgb = own ? Models.pvpColor() : HitParticles.color();
        hand.edge = own ? HandGlow.lighten(hand.rgb) : HitParticles.light();
        if (WeaponGlow.items) {
            hand.rgb = WeaponGlow.color(0f);
            hand.edge = HandGlow.lighten(hand.rgb);
        }
        hand.steps = Polish.lite() ? 2 : 6;
        // Точки уже переведены в общие координаты, поэтому матрица здесь пустая.
        queue.submitCustom(IDENTITY, RenderLayers.debugQuads(), hand);
    }

    private static void store(float[] array, int at) {
        array[at] = SCRATCH.x;
        array[at + 1] = SCRATCH.y;
        array[at + 2] = SCRATCH.z;
    }

    private static float axis(float a, float b, float c, float d, float t) {
        return 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    private static int alpha(long now, long time, float speed, long life) {
        float left = Math.max(0f, 1f - (now - time) / (float) life);
        // Хвост гаснет по экспоненте.
        float ease = left <= 0f ? 0f : (float) Math.pow(2, -6 * (1 - left)) * left;
        return (int) (170 * ease * speed);
    }
}
