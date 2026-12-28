package me.armorhud;

import java.util.ArrayList;
import java.util.List;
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

    private record Cut(Vector3f base, Vector3f tip, long time) {}

    private static final List<Cut> RIGHT = new ArrayList<>();
    private static final List<Cut> LEFT = new ArrayList<>();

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
        int look = style;
        List<Cut> cuts = leftArm ? LEFT : RIGHT;
        long now = System.currentTimeMillis();
        cuts.removeIf(cut -> now - cut.time() > life);

        Matrix4f position = matrices.peek().getPositionMatrix();
        cuts.add(new Cut(position.transformPosition(new Vector3f(from0, from0, 0.5f)),
            position.transformPosition(new Vector3f(to0, to0, 0.5f)), now));
        if (cuts.size() < 2) {
            return;
        }
        List<Cut> copy = new ArrayList<>(cuts);
        int rgb = Models.pvpColor() >= 0 ? Models.pvpColor() : HitParticles.color();
        int edge = HandGlow.lighten(rgb);
        int steps = Polish.lite() ? 2 : 6;
        // Точки уже переведены в общие координаты, поэтому матрица здесь пустая.
        queue.submitCustom(new MatrixStack(), RenderLayers.debugQuads(), (entry, consumer) -> {
            for (int i = 1; i < copy.size(); i++) {
                Cut before = copy.get(Math.max(0, i - 2)), old = copy.get(i - 1);
                Cut young = copy.get(i), after = copy.get(Math.min(copy.size() - 1, i + 1));
                // Пока меч почти не двигается, следа нет.
                float speed = Math.min(1f, Math.max(0f, (old.tip().distance(young.tip()) - 0.012f) * 25f));
                int from = alpha(now, old.time(), speed, life), to = alpha(now, young.time(), speed, life);
                if (from < 4 && to < 4) {
                    continue;
                }
                // Сплайн Катмулла–Рома: дуга остаётся круглой даже при низком FPS.
                Vector3f p = old.base(), q = old.tip();
                int a = from;
                for (int k = 1; k <= steps; k++) {
                    float u = k / (float) steps;
                    Vector3f s = spline(before.base(), old.base(), young.base(), after.base(), u);
                    Vector3f r = spline(before.tip(), old.tip(), young.tip(), after.tip(), u);
                    int b = Math.round(from + (to - from) * u);
                    int c = rgb;
                    if (look == 4) { // Комета: белая у меча, цветная в хвосте.
                        c = from + (to - from) * u > 90 ? edge : rgb;
                    }
                    if (look == 3) { // Двойной: две полосы с просветом.
                        band(entry, consumer, p, q, r, s, 0f, 0.3f, a, b, c);
                        band(entry, consumer, p, q, r, s, 0.7f, 1f, a, b, c);
                    } else {
                        ribbon(entry, consumer, p, q, r, s, (a / 8) << 24 | c, a << 24 | c,
                            b << 24 | c, (b / 8) << 24 | c);
                    }
                    if (look == 2) { // Неон: мягкое свечение за остриём и белая сердцевина.
                        band(entry, consumer, p, q, r, s, 1f, 1.3f, a / 3, b / 3, rgb);
                        band(entry, consumer, p, q, r, s, 0.55f, 0.75f, a, b, edge);
                    }
                    // Яркая тонкая кромка у самого острия.
                    band(entry, consumer, p, q, r, s, 0.9f, 1f, a, b, edge);
                    p = s;
                    q = r;
                    a = b;
                }
            }
        });
    }

    /** Полоса между долями from и to ширины следа (0 у основания, 1 у острия). */
    private static void band(MatrixStack.Entry entry, VertexConsumer consumer, Vector3f p, Vector3f q,
            Vector3f r, Vector3f s, float from, float to, int a, int b, int rgb) {
        ribbon(entry, consumer, new Vector3f(p).lerp(q, from), new Vector3f(p).lerp(q, to),
            new Vector3f(s).lerp(r, to), new Vector3f(s).lerp(r, from),
            a << 24 | rgb, a << 24 | rgb, b << 24 | rgb, b << 24 | rgb);
    }

    private static void ribbon(MatrixStack.Entry entry, VertexConsumer consumer, Vector3f p, Vector3f q,
            Vector3f r, Vector3f s, int cp, int cq, int cr, int cs) {
        consumer.vertex(entry, p.x, p.y, p.z).color(cp);
        consumer.vertex(entry, q.x, q.y, q.z).color(cq);
        consumer.vertex(entry, r.x, r.y, r.z).color(cr);
        consumer.vertex(entry, s.x, s.y, s.z).color(cs);
    }

    private static Vector3f spline(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float t) {
        return new Vector3f(axis(a.x, b.x, c.x, d.x, t), axis(a.y, b.y, c.y, d.y, t), axis(a.z, b.z, c.z, d.z, t));
    }

    private static float axis(float a, float b, float c, float d, float t) {
        return 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    private static int alpha(long now, long time, float speed, long life) {
        float left = Math.max(0f, 1f - (now - time) / (float) life);
        return (int) (150 * left * left * speed);
    }
}
