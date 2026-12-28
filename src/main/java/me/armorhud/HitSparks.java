package me.armorhud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Искры, звёзды и сердечки при ударе: разлетаются, тормозят и тают. За стенами не видны. */
public class HitSparks {
    public static final String[] STYLES = {"Всё вместе", "Искры", "Звёзды", "Сердечки", "Простая пыль"};
    public static int style = 0;

    private static final int SPARK = 0, STAR = 1, HEART = 2;
    private static final int LIMIT = 200;
    private static final double DRAG = 4.0;

    private record Bit(Vec3d start, Vec3d speed, long born, long life, int type, double size) {}

    private static final List<Bit> BITS = new ArrayList<>();

    private record Ring(Vec3d center, long born) {}

    private static final List<Ring> RINGS = new ArrayList<>();

    public static void burst(Entity target) {
        Vec3d center = target.getBoundingBox().getCenter();
        long now = System.currentTimeMillis();
        RINGS.add(new Ring(center, now));
        while (RINGS.size() > 6) {
            RINGS.remove(0);
        }
        int count = Polish.lite() ? 14 : 28;
        for (int i = 0; i < count; i++) {
            int type = style == 0 ? (i % 2 == 0 ? SPARK : i % 4 == 1 ? STAR : HEART) : style - 1;
            double angle = Math.random() * Math.PI * 2;
            double speed = 2.5 + Math.random() * 3.5;
            Vec3d velocity = new Vec3d(Math.cos(angle) * speed, -1 + Math.random() * 4.5, Math.sin(angle) * speed);
            double size = type == SPARK ? 0.03 : 0.07 + Math.random() * 0.05;
            BITS.add(new Bit(center, velocity, now, 650 + (long) (Math.random() * 500), type, size));
        }
        while (BITS.size() > LIMIT) {
            BITS.remove(0);
        }
    }

    public static void clear() {
        BITS.clear();
        RINGS.clear();
    }

    public static void render() {
        long now = System.currentTimeMillis();
        BITS.removeIf(bit -> now - bit.born() > bit.life());
        RINGS.removeIf(ring -> now - ring.born() > 320);
        if (BITS.isEmpty() && RINGS.isEmpty()) {
            return;
        }
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        Vec3d forward = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch),
            Math.cos(yaw) * Math.cos(pitch));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = right.crossProduct(forward);
        int rgb = HitParticles.color();
        int light = mix(rgb, 0.65);

        for (Ring ring : RINGS) {
            double k = (now - ring.born()) / 320.0;
            double r = 0.15 + 1.1 * (1 - Math.pow(1 - k, 3));
            double thin = 0.09 * (1 - k);
            int flash = (int) (255 * (1 - k));
            Glow.star(ring.center(), 0.2 * (1 - k), flash << 24 | light & 0xFFFFFF);
            Glow.add(ring.center(), 0.3 * (0.4 + k), flash / 2 << 24 | light & 0xFFFFFF);
            int color = argb(190 * (1 - k), light);
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12, b = (i + 1) * Math.PI / 12;
                quad(point(ring.center(), right, up, r, a), point(ring.center(), right, up, r, b),
                    point(ring.center(), right, up, r - thin, b), point(ring.center(), right, up, r - thin, a), color);
            }
        }

        for (Bit bit : BITS) {
            double t = (now - bit.born()) / 1000.0;
            double age = (now - bit.born()) / (double) bit.life();
            double travel = (1 - Math.exp(-DRAG * t)) / DRAG;
            Vec3d pos = bit.start().add(bit.speed().multiply(travel)).add(0, -1.2 * t * t, 0);
            double fade = 1 - age * age;
            // Быстро «выскакивает», потом уменьшается.
            double size = bit.size() * Math.min(1, age * 8) * (1 - 0.5 * age);
            if (bit.type() == SPARK) {
                Vec3d now3 = bit.speed().multiply(Math.exp(-DRAG * t)).add(0, -2.4 * t, 0);
                Vec3d dir = now3.normalize();
                double length = size + now3.length() * 0.05;
                spark(pos, dir, forward, length * 1.3, size * 2.2, argb(60 * fade, rgb));
                spark(pos, dir, forward, length, size * 0.7, argb(255 * fade, light));
            } else if (bit.type() == STAR) {
                double spin = Math.sin(t * 5 + size * 90) * 0.35;
                size *= 0.8 + 0.3 * Math.abs(Math.sin(t * 16 + bit.born() % 7 + bit.speed().x * 3)); // мерцание
                star(pos, right, up, size * 2.0, spin, argb(65 * fade, rgb));
                star(pos, right, up, size * 1.2, spin, argb(255 * fade, light));
            } else {
                heart(pos, right, up, size * 1.7, argb(60 * fade, rgb));
                heart(pos, right, up, size, argb(235 * fade, rgb));
                heart(pos, right, up, size * 0.45, argb(220 * fade, light));
            }
        }
    }

    private static void spark(Vec3d p, Vec3d dir, Vec3d forward, double length, double width, int argb) {
        Vec3d side = dir.crossProduct(forward).normalize().multiply(width);
        quad(p.add(dir.multiply(length)), p.add(side), p.subtract(dir.multiply(length)), p.subtract(side), argb);
    }

    private static void star(Vec3d c, Vec3d right, Vec3d up, double r, double spin, int argb) {
        for (int i = 0; i < 4; i++) {
            double a = spin + i * Math.PI / 2;
            quad(c, point(c, right, up, r * 0.26, a - Math.PI / 4), point(c, right, up, r, a),
                point(c, right, up, r * 0.26, a + Math.PI / 4), argb);
        }
    }

    private static void heart(Vec3d c, Vec3d right, Vec3d up, double r, int argb) {
        int n = 16;
        for (int i = 0; i < n; i++) {
            Vec3d a = heartPoint(c, right, up, r, -Math.PI * 2 * i / n);
            Vec3d b = heartPoint(c, right, up, r, -Math.PI * 2 * (i + 1) / n);
            quad(c, a, b, b, argb);
        }
    }

    private static Vec3d heartPoint(Vec3d c, Vec3d right, Vec3d up, double r, double t) {
        double x = Math.pow(Math.sin(t), 3);
        double y = (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 16;
        return c.add(right.multiply(x * r)).add(up.multiply(y * r));
    }

    private static Vec3d point(Vec3d c, Vec3d right, Vec3d up, double r, double a) {
        return c.add(right.multiply(Math.cos(a) * r)).add(up.multiply(Math.sin(a) * r));
    }

    private static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int argb) {
        if ((argb >>> 24) > 3) {
            GizmoDrawing.quad(a, b, c, d, DrawStyle.filled(argb));
        }
    }

    private static int argb(double alpha, int rgb) {
        return (int) Math.max(0, Math.min(255, alpha)) << 24 | rgb;
    }

    /** Смешивает цвет с белым. */
    private static int mix(int rgb, double white) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        return (int) (r + (255 - r) * white) << 16 | (int) (g + (255 - g) * white) << 8
            | (int) (b + (255 - b) * white);
    }
}
