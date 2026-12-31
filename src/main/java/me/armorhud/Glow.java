package me.armorhud;

import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import me.armorhud.mixin.CameraAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** Отрисовщик свечения: шары, звёзды, ленты и кольца. Свет складывается. */
public class Glow {
    public static boolean enabled = true;
    public static int power = 75; // %, яркость свечения
    public static final String[] FLOW_NAMES = {"Выкл", "Мягкий", "Радуга"};
    public static int flow = 1;

    private static final float[] HSB = new float[3];

    /** Переливание: цвет волной меняется со временем. */
    public static int flow(int argb, double phase) {
        if (flow == 0) {
            return argb;
        }
        double t = System.currentTimeMillis() % 6_000 / 6_000.0;
        float[] hsb = java.awt.Color.RGBtoHSB(argb >> 16 & 255, argb >> 8 & 255, argb & 255, HSB);
        double wave = Math.sin((t + phase) * Math.PI * 2);
        float hue = flow == 2 ? (float) ((t + phase) % 1.0) : hsb[0] + (float) (0.07 * wave);
        float sat = flow == 2 ? Math.max(0.65f, hsb[1]) : hsb[1];
        float light = Math.min(1f, hsb[2] * (float) (1.0 + 0.18 * wave));
        return argb & 0xFF000000 | java.awt.Color.HSBtoRGB(hue, sat, light) & 0xFFFFFF;
    }

    private static final Identifier ORB = tex("glow"), STAR = tex("star"), RING = tex("ring"), BEAM = tex("beam");
    private static RenderLayer dustLayer, orbLayer, starLayer, ringLayer, beamLayer, frameLayer;

    /** Точки свечения в готовых массивах: на кадр не создаётся ни одного объекта. */
    private static final class Spots {
        final double[] x, y, z;
        final float[] size;
        final int[] argb;
        final boolean[] star;
        int count;

        Spots(int max) {
            x = new double[max];
            y = new double[max];
            z = new double[max];
            size = new float[max];
            argb = new int[max];
            star = new boolean[max];
        }

        void put(double px, double py, double pz, float s, int colour, boolean isStar) {
            if (count < size.length) {
                x[count] = px;
                y[count] = py;
                z[count] = pz;
                size[count] = s;
                argb[count] = colour;
                star[count] = isStar;
                count++;
            }
        }
    }

    /** Ленты: по шесть координат на штуку. */
    private static final class Beams {
        final double[] p;
        final float[] width;
        final int[] argb;
        int count;

        Beams(int max) {
            p = new double[max * 6];
            width = new float[max];
            argb = new int[max];
        }

        void put(double ax, double ay, double az, double bx, double by, double bz, float w, int colour) {
            if (count < width.length) {
                int i = count * 6;
                p[i] = ax;
                p[i + 1] = ay;
                p[i + 2] = az;
                p[i + 3] = bx;
                p[i + 4] = by;
                p[i + 5] = bz;
                width[count] = w;
                argb[count] = colour;
                count++;
            }
        }
    }

    private static final Spots SPOTS = new Spots(1500);
    private static final Spots HALOS = new Spots(2500);
    private static final Beams BEAMS = new Beams(1500);
    private static final Beams HALO_BEAMS = new Beams(2000);
    private static final int MAX_RINGS = 64;
    private static final double[] RING_POS = new double[MAX_RINGS * 3];
    private static final float[] RING_RADIUS = new float[MAX_RINGS];
    private static final int[] RING_ARGB = new int[MAX_RINGS];
    private static int rings;

    /** Положение и направление камеры этого кадра. */
    private static double eyeX, eyeY, eyeZ, fwdX, fwdY, fwdZ = 1;
    private static float rightX, rightZ, upX, upY, upZ;

    /** Позади камеры дальше, чем на размер спрайта: рисовать незачем. */
    private static boolean behind(double x, double y, double z) {
        return (x - eyeX) * fwdX + (y - eyeY) * fwdY + (z - eyeZ) * fwdZ < -1.5;
    }

    /** Фигура радиуса margin целиком за спиной камеры. */
    static boolean outOfView(double x, double y, double z, double margin) {
        return (x - eyeX) * fwdX + (y - eyeY) * fwdY + (z - eyeZ) * fwdZ < -margin;
    }

    /** Отрезок целиком за спиной камеры. */
    static boolean hidden(Vec3d a, Vec3d b) {
        return behind(a.x, a.y, a.z) && behind(b.x, b.y, b.z);
    }

    static boolean hidden(double ax, double ay, double az, double bx, double by, double bz) {
        return behind(ax, ay, az) && behind(bx, by, bz);
    }

    /** Лента свечения в этой точке действительно будет нарисована. */
    static boolean covers(double x, double y, double z) {
        return on() && !far(x, y, z);
    }

    /** Свечение включено игроком и не перекрыто режимом Ultra. */
    public static boolean on() {
        return enabled && !Ultra.enabled;
    }

    private static boolean far(double x, double y, double z) {
        double dx = x - eyeX, dy = y - eyeY, dz = z - eyeZ;
        return dx * dx + dy * dy + dz * dz >= 40 * 40;
    }

    /** 0 у самого глаза, 1 дальше 1.3 блока. */
    static double nearFade(double x, double y, double z) {
        double dx = x - eyeX, dy = y - eyeY, dz = z - eyeZ;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        return Math.max(0, Math.min(1, (d - 0.4) / 0.9));
    }

    private static void camera() {
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        Vec3d eye = ((CameraAccessor) camera).armorhud$pos();
        eyeX = eye.x;
        eyeY = eye.y;
        eyeZ = eye.z;
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        double sy = Math.sin(yaw), cy = Math.cos(yaw), sp = Math.sin(pitch), cp = Math.cos(pitch);
        fwdX = -sy * cp;
        fwdY = -sp;
        fwdZ = cy * cp;
        rightX = (float) -cy;
        rightZ = (float) -sy;
        upX = (float) (-sy * sp);
        upY = (float) cp;
        upZ = (float) (cy * sp);
    }

    /** Ореол вокруг закрашенной фигуры (перо крыла, грань шляпы, частица). */
    static void halo(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int rgb, float alpha) {
        halo(a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, d.x, d.y, d.z, rgb, alpha);
    }

    static void halo(double ax, double ay, double az, double bx, double by, double bz,
            double cx, double cy, double cz, double dx, double dy, double dz, int rgb, float alpha) {
        float level = BloomFx.level();
        if (level <= 0 || !on() || HALOS.count >= HALOS.size.length) {
            return;
        }
        int al = Math.min(255, (int) (CombatFocus.scale(alpha) * level * 30));
        if (al < 2) {
            return;
        }
        double x = (ax + bx + cx + dx) * 0.25, y = (ay + by + cy + dy) * 0.25,
            z = (az + bz + cz + dz) * 0.25;
        if (behind(x, y, z) || far(x, y, z)) {
            return;
        }
        double first = (ax - x) * (ax - x) + (ay - y) * (ay - y) + (az - z) * (az - z);
        double third = (cx - x) * (cx - x) + (cy - y) * (cy - y) + (cz - z) * (cz - z);
        double radius = Math.sqrt(Math.max(first, third));
        // Большие плоскости (небо, круги на земле) не подсвечиваем.
        if (radius > 0.9) {
            return;
        }
        HALOS.put(x, y, z, (float) (radius * 1.9 + 0.03), al << 24 | rgb & 0xFFFFFF, false);
    }

    /** Широкий мягкий слой вокруг светящейся линии. */
    static void haloBeam(Vec3d from, Vec3d to, double width, int rgb, float alpha) {
        haloBeam(from.x, from.y, from.z, to.x, to.y, to.z, width, rgb, alpha);
    }

    static void haloBeam(double ax, double ay, double az, double bx, double by, double bz,
            double width, int rgb, float alpha) {
        float level = BloomFx.level();
        int al = Math.min(255, (int) (CombatFocus.scale(alpha) * level * 48));
        if (al >= 2 && on() && !far(ax, ay, az) && !hidden(ax, ay, az, bx, by, bz)) {
            HALO_BEAMS.put(ax, ay, az, bx, by, bz, (float) (width * 3.5), al << 24 | rgb & 0xFFFFFF);
        }
    }

    private static Identifier tex(String name) {
        return Identifier.of("armorhud", "textures/fx/" + name + ".png");
    }

    private record Frame(Vec3d center, Vec3d x, Vec3d y, int argb) {}
    private static final List<Frame> FRAMES = new ArrayList<>();
    private static final Identifier FRAME = tex("esp_frame");

    /** Плоская картинка рамки TargetESP: x и y — половины ширины и высоты в мире. */
    static void frame(Vec3d center, Vec3d x, Vec3d y, int argb) {
        FRAMES.add(new Frame(center, x, y, argb));
    }

    /** Начало кадра: очистка и новое положение камеры. */
    public static void clear() {
        FRAMES.clear();
        rings = 0;
        SPOTS.count = 0;
        BEAMS.count = 0;
        HALOS.count = 0;
        HALO_BEAMS.count = 0;
        camera();
    }

    /**
     * Кладёт точку. true — вопрос решён (нарисуется или заведомо не видна),
     * false — свечение здесь не рисуется и нужен обычный кружок.
     */
    private static boolean put(double x, double y, double z, double radius, int argb, boolean star) {
        if (!on() || SPOTS.count >= SPOTS.size.length || far(x, y, z)) {
            return false;
        }
        double near = nearFade(x, y, z);
        if (near <= 0) {
            return true;
        }
        if (near < 1) {
            argb = (int) ((argb >>> 24) * near) << 24 | argb & 0xFFFFFF;
        }
        if (!behind(x, y, z)) {
            SPOTS.put(x, y, z, (float) radius, CombatFocus.apply(argb), star);
        }
        return true;
    }

    public static boolean add(Vec3d pos, double radius, int argb) {
        // Примерно каждая пятая частица становится звездой: выбор зависит от размера и не мигает.
        boolean star = (Math.floorMod((long) (radius * 100_000), 5L)) == 0;
        return put(pos.x, pos.y, pos.z, radius, argb, star);
    }

    /** То же по числам, без Vec3d. */
    static boolean add(double x, double y, double z, double radius, int argb) {
        boolean star = (Math.floorMod((long) (radius * 100_000), 5L)) == 0;
        return put(x, y, z, radius, argb, star);
    }

    static double eyeX() {
        return eyeX;
    }

    static double eyeY() {
        return eyeY;
    }

    static double eyeZ() {
        return eyeZ;
    }

    public static void star(Vec3d pos, double radius, int argb) {
        put(pos.x, pos.y, pos.z, radius, argb, true);
    }

    /** Мягкая точка без звёздного варианта: для силуэтных контуров PlayerGlow. */
    public static boolean soft(Vec3d pos, double radius, int argb) {
        return put(pos.x, pos.y, pos.z, radius, argb, false);
    }

    static void soft(double x, double y, double z, double radius, int argb) {
        put(x, y, z, radius, argb, false);
    }

    public static void beam(Vec3d from, Vec3d to, double width, int argb) {
        beam(from.x, from.y, from.z, to.x, to.y, to.z, width, argb);
    }

    static void beam(double ax, double ay, double az, double bx, double by, double bz, double width, int argb) {
        if (on() && !far(ax, ay, az) && !hidden(ax, ay, az, bx, by, bz)) {
            BEAMS.put(ax, ay, az, bx, by, bz, (float) width, CombatFocus.apply(argb));
        }
    }

    /** Светящееся кольцо, лежащее на земле. */
    public static void ring(Vec3d center, double radius, int argb) {
        ring(center.x, center.y, center.z, radius, argb);
    }

    static void ring(double x, double y, double z, double radius, int argb) {
        if (on() && rings < MAX_RINGS && !far(x, y, z)) {
            RING_POS[rings * 3] = x;
            RING_POS[rings * 3 + 1] = y;
            RING_POS[rings * 3 + 2] = z;
            RING_RADIUS[rings] = (float) radius;
            RING_ARGB[rings] = CombatFocus.apply(argb);
            rings++;
        }
    }

    public static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        double time = System.currentTimeMillis() % 100_000 / 140.0;
        DustField.update(client);

        // Все мягкие точки (ореолы, частицы, пылинки) уходят в видеокарту одним вызовом.
        if (HALOS.count > 0 || SPOTS.count > 0) {
            BufferBuilder b = begin();
            for (int i = 0; i < HALOS.count; i++) {
                sprite(b, (float) (HALOS.x[i] - eyeX), (float) (HALOS.y[i] - eyeY), (float) (HALOS.z[i] - eyeZ),
                    HALOS.size[i], HALOS.argb[i], 1f);
            }
            spots(b, false, time);
            var built = b.endNullable();
            if (built != null) {
                if (orbLayer == null) {
                    orbLayer = RenderLayers.energySwirl(ORB, 0f, 0f);
                }
                EffectBloom.draw(orbLayer, built);
            }
        }
        if (DustField.active()) {
            if (dustLayer == null) {
                dustLayer = RenderLayers.energySwirl(me.armorhud.render.ProceduralTextures.softLight(), 0f, 0f);
            }
            BufferBuilder b = begin();
            DustField.emit(b);
            var built = b.endNullable();
            if (built != null) {
                EffectBloom.draw(dustLayer, built);
            }
        }
        if (SPOTS.count > 0) {
            BufferBuilder b = begin();
            spots(b, true, time);
            var built = b.endNullable();
            if (built != null) {
                if (starLayer == null) {
                    starLayer = RenderLayers.energySwirl(STAR, 0f, 0f);
                }
                EffectBloom.draw(starLayer, built);
            }
        }
        if (HALO_BEAMS.count > 0 || BEAMS.count > 0) {
            BufferBuilder b = begin();
            beams(b, HALO_BEAMS, false);
            beams(b, BEAMS, true);
            var built = b.endNullable();
            if (built != null) {
                if (beamLayer == null) {
                    beamLayer = RenderLayers.energySwirl(BEAM, 0f, 0f);
                }
                EffectBloom.draw(beamLayer, built);
            }
        }
        if (rings > 0) {
            BufferBuilder b = begin();
            for (int i = 0; i < rings; i++) {
                float cx = (float) (RING_POS[i * 3] - eyeX), cy = (float) (RING_POS[i * 3 + 1] - eyeY),
                    cz = (float) (RING_POS[i * 3 + 2] - eyeZ);
                float s = RING_RADIUS[i] / 0.78f;
                int colour = flow(RING_ARGB[i], RING_RADIUS[i] * 0.4);
                flat(b, cx, cy, cz, s, colour, 1f);
                // Мягкий пульсирующий ореол вокруг кольца.
                float o = s * (float) (1.1 + 0.05 * Math.sin(time * 0.6));
                flat(b, cx, cy + 0.02f, cz, o, colour, 0.4f);
            }
            if (ringLayer == null) {
                ringLayer = RenderLayers.energySwirl(RING, 0f, 0f);
            }
            EffectBloom.draw(ringLayer, b.end());
        }
        if (!FRAMES.isEmpty()) {
            Vec3d eye = new Vec3d(eyeX, eyeY, eyeZ);
            BufferBuilder b = begin();
            for (Frame fr : FRAMES) {
                Vec3d c = fr.center().subtract(eye);
                int a = fr.argb() >>> 24, r = fr.argb() >> 16 & 255, g = fr.argb() >> 8 & 255, bl = fr.argb() & 255;
                Vec3d[] p = {c.subtract(fr.x()).subtract(fr.y()), c.add(fr.x()).subtract(fr.y()),
                    c.add(fr.x()).add(fr.y()), c.subtract(fr.x()).add(fr.y())};
                float[][] uv = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};
                for (int i = 0; i < 4; i++) {
                    b.vertex((float) p[i].x, (float) p[i].y, (float) p[i].z).color(r, g, bl, a)
                        .texture(uv[i][0], uv[i][1]).overlay(0, 10).light(240, 240).normal(0f, 1f, 0f);
                }
            }
            if (frameLayer == null) {
                frameLayer = RenderLayers.entityTranslucentEmissive(FRAME);
            }
            frameLayer.draw(b.end());
        }
    }

    private static void spots(BufferBuilder b, boolean stars, double time) {
        boolean soft = !stars && !Polish.lite();
        for (int i = 0; i < SPOTS.count; i++) {
            if (SPOTS.star[i] != stars) {
                continue;
            }
            float x = (float) (SPOTS.x[i] - eyeX), y = (float) (SPOTS.y[i] - eyeY), z = (float) (SPOTS.z[i] - eyeZ);
            float base = SPOTS.size[i];
            int argb = SPOTS.argb[i];
            // Мерцание: у каждой частицы своя фаза.
            float twinkle = 0.85f + 0.15f * (float) Math.sin(time + base * 900);
            float size = base * (stars ? 6.5f : 4.2f) * twinkle;
            int colour = flow(argb, (SPOTS.x[i] + SPOTS.y[i] + SPOTS.z[i]) * 0.25);
            if (soft) {
                int pale = colour & 0xFF000000 | Solid.mix(colour & 0xFFFFFF, 0xFFFFFF, 0.18);
                sprite(b, x, y, z, size * 2.3f, pale, 0.3f);
            }
            sprite(b, x, y, z, size, colour, 1f);
            sprite(b, x, y, z, base * 1.3f, argb & 0xFF000000 | 0xFFFFFF, 0.4f);
        }
    }

    private static void beams(BufferBuilder b, Beams list, boolean core) {
        for (int i = 0; i < list.count; i++) {
            int o = i * 6;
            float ax = (float) (list.p[o] - eyeX), ay = (float) (list.p[o + 1] - eyeY),
                az = (float) (list.p[o + 2] - eyeZ);
            float bx = (float) (list.p[o + 3] - eyeX), by = (float) (list.p[o + 4] - eyeY),
                bz = (float) (list.p[o + 5] - eyeZ);
            float dx = bx - ax, dy = by - ay, dz = bz - az;
            float mx = ax + bx, my = ay + by, mz = az + bz;
            float sx = dy * mz - dz * my, sy = dz * mx - dx * mz, sz = dx * my - dy * mx;
            float length = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (length < 3.0e-5f) {
                continue;
            }
            float k = list.width[i] / length;
            sx *= k;
            sy *= k;
            sz *= k;
            ribbon(b, ax, ay, az, bx, by, bz, sx, sy, sz, list.argb[i], 1f);
            if (core) {
                ribbon(b, ax, ay, az, bx, by, bz, sx * 0.25f, sy * 0.25f, sz * 0.25f,
                    list.argb[i] & 0xFF000000 | 0xFFFFFF, 0.3f);
            }
        }
    }

    private static BufferBuilder begin() {
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
    }

    private static void ribbon(BufferBuilder b, float ax, float ay, float az, float bx, float by, float bz,
            float sx, float sy, float sz, int argb, float gain) {
        int c = shade(argb, gain * power / 100f);
        vertex(b, ax - sx, ay - sy, az - sz, 0, 1, c);
        vertex(b, ax + sx, ay + sy, az + sz, 1, 1, c);
        vertex(b, bx + sx, by + sy, bz + sz, 1, 0, c);
        vertex(b, bx - sx, by - sy, bz - sz, 0, 0, c);
    }

    private static void flat(BufferBuilder b, float x, float y, float z, float s, int argb, float gain) {
        int c = shade(argb, gain * power / 100f);
        vertex(b, x - s, y, z - s, 0, 1, c);
        vertex(b, x + s, y, z - s, 1, 1, c);
        vertex(b, x + s, y, z + s, 1, 0, c);
        vertex(b, x - s, y, z + s, 0, 0, c);
    }

    private static void sprite(BufferBuilder b, float x, float y, float z, float s, int argb, float gain) {
        billboard(b, x, y, z, rightX * s, 0f, rightZ * s, upX * s, upY * s, upZ * s,
            shade(argb, gain * power / 100f));
    }

    /** Квадрат лицом к камере, повёрнутый на angle; w и h — половины сторон. */
    static void turned(BufferBuilder b, float x, float y, float z, float w, float h, float angle, int argb) {
        float c = (float) Math.cos(angle), s = (float) Math.sin(angle);
        billboard(b, x, y, z, (rightX * c + upX * s) * w, upY * s * w, (rightZ * c + upZ * s) * w,
            (upX * c - rightX * s) * h, upY * c * h, (upZ * c - rightZ * s) * h, shade(argb, 1f));
    }

    private static void billboard(BufferBuilder b, float x, float y, float z, float ax, float ay, float az,
            float bx, float by, float bz, int c) {
        vertex(b, x - ax - bx, y - ay - by, z - az - bz, 0, 1, c);
        vertex(b, x + ax - bx, y + ay - by, z + az - bz, 1, 1, c);
        vertex(b, x + ax + bx, y + ay + by, z + az + bz, 1, 0, c);
        vertex(b, x - ax + bx, y - ay + by, z - az + bz, 0, 0, c);
    }

    /** Слой складывает свет, поэтому альфа превращается в яркость. */
    private static int shade(int argb, float gain) {
        float k = (argb >>> 24) / 255f * gain;
        int r = Math.min(255, (int) ((argb >> 16 & 255) * k));
        int g = Math.min(255, (int) ((argb >> 8 & 255) * k));
        int bl = Math.min(255, (int) ((argb & 255) * k));
        return r << 16 | g << 8 | bl;
    }

    private static void vertex(BufferBuilder buffer, float x, float y, float z, float u, float v, int rgb) {
        buffer.vertex(x, y, z)
            .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255)
            .texture(u, v)
            .overlay(0, 10)
            .light(240, 240)
            .normal(0f, 1f, 0f);
    }
}
