package me.armorhud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Линия, которая вьётся за игроком: 8 форм, 7 расцветок, анимация. */
public class Trail {
    public static final String[] STYLES = {"Выкл", "Лента", "Неон", "Двойная", "Волна", "ДНК", "Молния", "Искры", "Кометы", "Тройная", "Пунктир"};
    public static final String[] COLORS = {"Как тема", "Радуга", "Свой", "Градиент", "Огонь", "Лёд", "Закат"};

    public static int style = 0;
    public static int color = 1;
    public static int hue = 280;   // свой цвет и начало градиента
    public static int hue2 = 190;  // конец градиента
    public static int length = 900; // мс
    public static int width = 100;  // %
    public static int speed = 100;  // скорость анимации, %

    private record Point(Vec3d pos, long time) {}
    private static final List<Point> POINTS = new ArrayList<>();

    private static double anim;
    private static long animAt = System.currentTimeMillis();

    public static void clear() {
        POINTS.clear();
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (style == 0 || client.world == null || player == null || player.isInvisible() || player.isSpectator()) {
            POINTS.clear();
            return;
        }
        Vec3d pos = new Vec3d(player.getX(), player.getY(), player.getZ());
        // Телепорт или смена мира: не тянем линию через весь мир.
        if (!POINTS.isEmpty() && POINTS.get(POINTS.size() - 1).pos().squaredDistanceTo(pos) > 64) {
            POINTS.clear();
        }
        POINTS.add(new Point(pos, System.currentTimeMillis()));
    }

    public static void render(MinecraftClient client, float delta) {
        long now = System.currentTimeMillis();
        anim += Math.min(100, now - animAt) / 1000.0 * speed / 100.0;
        animAt = now;
        POINTS.removeIf(point -> now - point.time() > length);

        ClientPlayerEntity player = client.player;
        if (style == 0 || POINTS.size() < 2 || player.isInvisible() || player.isSpectator()
                || client.options.getPerspective().isFirstPerson()) {
            return;
        }

        // Последняя точка обгоняет модель, поэтому вместо неё берём положение этого кадра.
        List<Vec3d> path = new ArrayList<>();
        List<Float> ages = new ArrayList<>();
        for (int i = 0; i < POINTS.size() - 1; i++) {
            path.add(POINTS.get(i).pos());
            ages.add((now - POINTS.get(i).time()) / (float) length);
        }
        path.add(player.getLerpedPos(delta));
        ages.add(0f);

        int steps = Polish.lite() ? 2 : 4;
        int segments = path.size() - 1;
        Vec3d[] previous = null;
        for (int s = 0; s <= segments * steps; s++) {
            int i = Math.min(s / steps, segments - 1);
            double t = (s - i * steps) / (double) steps;
            Vec3d a = path.get(Math.max(0, i - 1));
            Vec3d b = path.get(i);
            Vec3d c = path.get(i + 1);
            Vec3d d = path.get(Math.min(segments, i + 2));
            Vec3d pos = new Vec3d(curve(a.x, b.x, c.x, d.x, t), curve(a.y, b.y, c.y, d.y, t),
                curve(a.z, b.z, c.z, d.z, t));
            float age = (float) (ages.get(i) + (ages.get(i + 1) - ages.get(i)) * t);

            // Поперёк пути: нужно для форм, которые расходятся в стороны.
            double dx = c.x - b.x;
            double dz = c.z - b.z;
            double flat = Math.sqrt(dx * dx + dz * dz);
            double sx = flat < 0.001 ? 0 : -dz / flat;
            double sz = flat < 0.001 ? 0 : dx / flat;

            Vec3d[] current = strands(pos, sx, sz, s / (double) steps, age);
            if (previous != null && b.squaredDistanceTo(c) > 0.0001) {
                draw(previous, current, s, age);
            }
            previous = current;
        }
    }

    /** Сглаживание Катмулла — Рома: линия идёт через точки плавной дугой. */
    static double curve(double a, double b, double c, double d, double t) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t
            + (3 * b - a - 3 * c + d) * t * t * t);
    }

    /** Точки всех нитей в одном месте пути. */
    private static Vec3d[] strands(Vec3d pos, double sx, double sz, double along, float age) {
        double wide = width / 100.0;
        double wave = along * 1.6 - anim * 8;
        switch (style) {
            case 1: {
                int count = Polish.lite() ? 4 : 7;
                Vec3d[] out = new Vec3d[count];
                for (int k = 0; k < count; k++) {
                    double h = 0.9 + (k / (count - 1.0) - 0.5) * 0.9 * wide * (1 - age * 0.5);
                    out[k] = pos.add(0, h, 0);
                }
                return out;
            }
            case 3:
                return new Vec3d[] {pos.add(sx * 0.3 * wide, 1.3, sz * 0.3 * wide),
                    pos.add(-sx * 0.3 * wide, 1.3, -sz * 0.3 * wide)};
            case 4: {
                double y = 0.9 + Math.sin(wave) * 0.35 * wide;
                return new Vec3d[] {pos.add(0, y, 0), pos.add(0, 1.8 - y, 0)};
            }
            case 5: {
                double r = 0.35 * wide;
                double cos = Math.cos(wave) * r;
                double sin = Math.sin(wave) * r;
                return new Vec3d[] {pos.add(sx * cos, 0.9 + sin, sz * cos), pos.add(-sx * cos, 0.9 - sin, -sz * cos)};
            }
            case 6: {
                // Изломы меняются несколько раз в секунду.
                double seed = Math.floor(anim * 14) * 7.31 + Math.floor(along * 2) * 3.77;
                double side = (noise(seed) - 0.5) * 0.6 * wide;
                double up = (noise(seed + 11.3) - 0.5) * 0.6 * wide;
                return new Vec3d[] {pos.add(sx * side, 0.9 + up, sz * side)};
            }
            case 9:
                return new Vec3d[] {pos.add(0, 0.9 - 0.45 * wide, 0), pos.add(0, 0.9, 0), pos.add(0, 0.9 + 0.45 * wide, 0)};
            default:
                return new Vec3d[] {pos.add(0, 0.9, 0)};
        }
    }

    private static double noise(double seed) {
        double v = Math.sin(seed) * 43758.5453;
        return v - Math.floor(v);
    }

    private static void draw(Vec3d[] from, Vec3d[] to, int step, float age) {
        float alpha = Math.max(0f, 1f - age);
        int rgb = colorAt(age);
        float thick = width / 100f;

        if (style == 10 && step / 3 % 2 == 0) {
            return; // разрыв пунктира
        }
        if (style == 7) {
            // Искры: редкие чёрточки, разлетающиеся вокруг пути.
            if (step % 2 == 0) {
                for (int k = 0; k < 3; k++) {
                    double seed = step * 13.1 + k * 57.7 + Math.floor(anim * 6);
                    Vec3d p = to[0].add((noise(seed) - 0.5) * 0.7, (noise(seed + 1) - 0.5) * 0.9,
                        (noise(seed + 2) - 0.5) * 0.7);
                    Lines.line(p, p.add(0, 0.06, 0), rgb, alpha, 6f * thick);
                }
            }
            return;
        }
        if (style == 8) {
            // Кометы: тонкий след, по которому бегут яркие сгустки.
            double head = ((step / 16.0 - anim * 1.5) % 1.0 + 1.0) % 1.0;
            Lines.line(from[0], to[0], rgb, alpha * 0.25f, 3f * thick);
            if (head < 0.3) {
                Lines.line(from[0], to[0], rgb, alpha, (float) (3 + head * 30) * thick);
            }
            return;
        }
        for (int k = 0; k < from.length; k++) {
            if (style == 2) {
                Lines.line(from[k], to[k], rgb, alpha * 0.3f, 16f * thick);
                Lines.line(from[k], to[k], rgb, alpha, 7f * thick);
                Lines.line(from[k], to[k], 0xFFFFFF, alpha, 2f * thick);
            } else if (style == 6) {
                Lines.line(from[k], to[k], rgb, alpha * 0.5f, 8f * thick);
                Lines.line(from[k], to[k], 0xFFFFFF, alpha, 2f * thick);
            } else {
                Lines.line(from[k], to[k], rgb, alpha * 0.9f, 5f * thick);
            }
        }
        // Перекладины «ДНК».
        if (style == 5 && step % 3 == 0) {
            Lines.line(to[0], to[1], rgb, alpha * 0.5f, 2f * thick);
        }
    }

    /** age: 0 у самой спины, 1 на конце хвоста. */
    static int colorAt(float age) {
        float flow = (float) (((age * 0.8 - anim * 0.5) % 1.0 + 1.0) % 1.0);
        float shimmer = (float) (0.85 + 0.15 * Math.sin(age * 12 - anim * 8));
        return switch (color) {
            case 1 -> hsb(flow, 0.75f, 1f);
            case 2 -> hsb(hue / 360f, 0.8f, shimmer);
            case 3 -> mix(hsb(hue / 360f, 0.8f, 1f), hsb(hue2 / 360f, 0.8f, 1f), 1 - Math.abs(flow * 2 - 1));
            case 4 -> hsb(0.02f + 0.11f * (1 - Math.abs(flow * 2 - 1)), 0.95f, 1f);
            case 5 -> mix(0x58C8FF, 0xF2FFFF, 1 - Math.abs(flow * 2 - 1));
            case 6 -> mix(0xFF5E8A, 0xFFB347, 1 - Math.abs(flow * 2 - 1));
            default -> mix(Theme.rgb(), 0xFFFFFF, (shimmer - 0.7f));
        };
    }

    private static int hsb(float h, float s, float b) {
        return java.awt.Color.HSBtoRGB(h, s, b) & 0xFFFFFF;
    }

    private static int mix(int a, int b, float part) {
        int r = (int) (((a >> 16) & 255) * (1 - part) + ((b >> 16) & 255) * part);
        int g = (int) (((a >> 8) & 255) * (1 - part) + ((b >> 8) & 255) * part);
        int bl = (int) ((a & 255) * (1 - part) + (b & 255) * part);
        return r << 16 | g << 8 | bl;
    }
}
