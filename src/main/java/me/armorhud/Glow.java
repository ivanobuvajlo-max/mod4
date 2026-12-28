package me.armorhud;

import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import me.armorhud.mixin.CameraAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** Отрисовщик свечения: шары, звёзды, ленты и кольца. Свет складывается. */
public class Glow {
    public static boolean enabled = true;
    public static int power = 100; // %, яркость свечения
    public static final String[] FLOW_NAMES = {"Выкл", "Мягкий", "Радуга"};
    public static int flow = 1;

    /** Переливание: цвет волной меняется со временем. */
    public static int flow(int argb, double phase) {
        if (flow == 0) {
            return argb;
        }
        double t = System.currentTimeMillis() % 6_000 / 6_000.0;
        float[] hsb = java.awt.Color.RGBtoHSB(argb >> 16 & 255, argb >> 8 & 255, argb & 255, null);
        double wave = Math.sin((t + phase) * Math.PI * 2);
        float hue = flow == 2 ? (float) ((t + phase) % 1.0) : hsb[0] + (float) (0.07 * wave);
        float sat = flow == 2 ? Math.max(0.65f, hsb[1]) : hsb[1];
        float light = Math.min(1f, hsb[2] * (float) (1.0 + 0.18 * wave));
        return argb & 0xFF000000 | java.awt.Color.HSBtoRGB(hue, sat, light) & 0xFFFFFF;
    }

    private static final Identifier ORB = tex("glow"), STAR = tex("star"), RING = tex("ring"), BEAM = tex("beam");
    private record Spot(Vec3d pos, float size, int argb, boolean star) {}
    private record Beam(Vec3d from, Vec3d to, float width, int argb) {}
    private record Ring(Vec3d center, float radius, int argb) {}
    private static final List<Spot> SPOTS = new ArrayList<>();
    private static final List<Beam> BEAMS = new ArrayList<>();
    private static final List<Ring> RINGS = new ArrayList<>();

    private static Identifier tex(String name) {
        return Identifier.of("armorhud", "textures/fx/" + name + ".png");
    }

    public static void clear() {
        SPOTS.clear();
        BEAMS.clear();
        RINGS.clear();
    }

    private static Vec3d eye() {
        return ((CameraAccessor) MinecraftClient.getInstance().gameRenderer.getCamera()).armorhud$pos();
    }

    private static boolean near(Vec3d pos) {
        return enabled && pos.squaredDistanceTo(eye()) < 40 * 40;
    }

    /** Возвращает false, если свечение здесь не рисуется и нужен обычный кружок. */
    public static boolean add(Vec3d pos, double radius, int argb) {
        if (SPOTS.size() >= 1500 || !near(pos)) {
            return false;
        }
        // Примерно каждая пятая частица становится звездой: выбор зависит от размера и не мигает.
        boolean star = (Math.floorMod((long) (radius * 100_000), 5L)) == 0;
        SPOTS.add(new Spot(pos, (float) radius, argb, star));
        return true;
    }

    public static void star(Vec3d pos, double radius, int argb) {
        if (SPOTS.size() < 1500 && near(pos)) {
            SPOTS.add(new Spot(pos, (float) radius, argb, true));
        }
    }

    public static void beam(Vec3d from, Vec3d to, double width, int argb) {
        if (BEAMS.size() < 1500 && near(from)) {
            BEAMS.add(new Beam(from, to, (float) width, argb));
        }
    }

    /** Светящееся кольцо, лежащее на земле. */
    public static void ring(Vec3d center, double radius, int argb) {
        if (RINGS.size() < 64 && near(center)) {
            RINGS.add(new Ring(center, (float) radius, argb));
        }
    }

    public static void draw() {
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        Vec3d eye = eye();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
        double time = System.currentTimeMillis() % 100_000 / 140.0;

        if (!BEAMS.isEmpty()) {
            BufferBuilder b = begin();
            for (Beam beam : BEAMS) {
                Vec3d from = beam.from().subtract(eye), to = beam.to().subtract(eye);
                Vec3d side = to.subtract(from).crossProduct(from.add(to));
                if (side.lengthSquared() < 1.0e-9) {
                    continue;
                }
                side = side.normalize().multiply(beam.width());
                quad(b, from.subtract(side), from.add(side), to.add(side), to.subtract(side), beam.argb(), 1f);
                Vec3d thin = side.multiply(0.25);
                quad(b, from.subtract(thin), from.add(thin), to.add(thin), to.subtract(thin),
                    beam.argb() & 0xFF000000 | 0xFFFFFF, 0.6f);
            }
            var built = b.endNullable();
            if (built != null) {
                RenderLayers.energySwirl(BEAM, 0f, 0f).draw(built);
            }
        }
        if (!RINGS.isEmpty()) {
            BufferBuilder b = begin();
            for (Ring ring : RINGS) {
                Vec3d c = ring.center().subtract(eye);
                double s = ring.radius() / 0.78;
                int colour = flow(ring.argb(), ring.radius() * 0.4);
                quad(b, c.add(-s, 0, -s), c.add(s, 0, -s), c.add(s, 0, s), c.add(-s, 0, s), colour, 1f);
                // Мягкий пульсирующий ореол вокруг кольца.
                double o = s * (1.1 + 0.05 * Math.sin(time * 0.6));
                quad(b, c.add(-o, 0.02, -o), c.add(o, 0.02, -o), c.add(o, 0.02, o), c.add(-o, 0.02, o), colour, 0.4f);
            }
            RenderLayers.energySwirl(RING, 0f, 0f).draw(b.end());
        }
        for (int pass = 0; pass < 2; pass++) {
            boolean stars = pass == 1;
            if (SPOTS.stream().noneMatch(s -> s.star() == stars)) {
                continue;
            }
            BufferBuilder b = begin();
            for (Spot spot : SPOTS) {
                if (spot.star() != stars) {
                    continue;
                }
                Vec3d at = spot.pos().subtract(eye);
                // Мерцание: у каждой частицы своя фаза.
                float twinkle = 0.85f + 0.15f * (float) Math.sin(time + spot.size() * 900);
                float size = spot.size() * (stars ? 6.5f : 4.2f) * twinkle;
                int colour = flow(spot.argb(), (spot.pos().x + spot.pos().y + spot.pos().z) * 0.25);
                if (!stars && !Polish.lite()) {
                    int pale = colour & 0xFF000000 | Solid.mix(colour & 0xFFFFFF, 0xFFFFFF, 0.4);
                    sprite(b, at, right, up, size * 2.3f, pale, 0.3f);
                }
                sprite(b, at, right, up, size, colour, 1f);
                sprite(b, at, right, up, spot.size() * 1.3f, spot.argb() & 0xFF000000 | 0xFFFFFF, 0.8f);
            }
            RenderLayers.energySwirl(stars ? STAR : ORB, 0f, 0f).draw(b.end());
        }
    }

    private static BufferBuilder begin() {
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
    }

    private static void sprite(BufferBuilder b, Vec3d at, Vec3d right, Vec3d up, float s, int argb, float gain) {
        Vec3d x = right.multiply(s), y = up.multiply(s);
        quad(b, at.subtract(x).subtract(y), at.add(x).subtract(y), at.add(x).add(y), at.subtract(x).add(y), argb, gain);
    }

    private static void quad(BufferBuilder buffer, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int argb, float gain) {
        float k = (argb >>> 24) / 255f * gain * power / 100f;
        int r = Math.min(255, (int) ((argb >> 16 & 255) * k));
        int g = Math.min(255, (int) ((argb >> 8 & 255) * k));
        int bl = Math.min(255, (int) ((argb & 255) * k));
        vertex(buffer, a, 0, 1, r, g, bl);
        vertex(buffer, b, 1, 1, r, g, bl);
        vertex(buffer, c, 1, 0, r, g, bl);
        vertex(buffer, d, 0, 0, r, g, bl);
    }

    private static void vertex(BufferBuilder buffer, Vec3d p, float u, float v, int r, int g, int b) {
        buffer.vertex((float) p.x, (float) p.y, (float) p.z)
            .color(r, g, b, 255)
            .texture(u, v)
            .overlay(0, 10)
            .light(240, 240)
            .normal(0f, 1f, 0f);
    }
}
