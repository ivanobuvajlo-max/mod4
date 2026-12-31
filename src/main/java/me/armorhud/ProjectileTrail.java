package me.armorhud;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Светящийся шлейф за стрелами и жемчугом Эндера с поддержкой Bloom.
 * Шлейф игрока живёт в Trail.java; здесь — снаряды.
 */
public class ProjectileTrail {
    public static boolean arrows = true;
    public static boolean pearls = true;
    public static int width = 100; // %

    private static final long LIFE = 650;
    private static final long FADE = 260;

    private record Point(Vec3d pos, long time) {}

    private static final class Track {
        final boolean pearl;
        final ArrayDeque<Point> points = new ArrayDeque<>();

        Track(boolean pearl) {
            this.pearl = pearl;
        }
    }

    private static final Map<Integer, Track> TRAILS = new HashMap<>();

    static boolean begin(MinecraftClient client, long now) {
        if (client.world == null || client.player == null || !arrows && !pearls) {
            TRAILS.clear();
            return false;
        }
        for (Track track : TRAILS.values()) {
            while (!track.points.isEmpty() && now - track.points.peekFirst().time() > LIFE) {
                track.points.pollFirst();
            }
        }
        TRAILS.values().removeIf(track -> track.points.isEmpty());
        return true;
    }

    static void accept(Entity entity, long now) {
        boolean isPearl = entity instanceof EnderPearlEntity;
        boolean isArrow = entity instanceof PersistentProjectileEntity;
        if ((isArrow && !arrows) || (isPearl && !pearls) || (!isArrow && !isPearl)
                || entity.getVelocity().lengthSquared() < 0.02) {
            return;
        }
        Vec3d pos = new Vec3d(entity.getX(), entity.getY(), entity.getZ());
        Track track = TRAILS.computeIfAbsent(entity.getId(), id -> new Track(isPearl));
        Point tail = track.points.peekLast();
        if (tail == null || tail.pos().squaredDistanceTo(pos) > 0.0025) {
            track.points.addLast(new Point(pos, now));
        }
    }

    public static void clear() {
        TRAILS.clear();
    }

    public static void render() {
        if (TRAILS.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        float thick = width / 100f;
        for (Track track : TRAILS.values()) {
            track.points.removeIf(point -> now - point.time() > LIFE);
            if (track.points.size() < 2) {
                continue;
            }
            int rgb = track.pearl ? 0x3DE0C0 : HitParticles.color();
            Point previous = null;
            for (Point b : track.points) {
                Point a = previous;
                previous = b;
                if (a == null) {
                    continue;
                }
                long left = LIFE - (now - b.time());
                float alpha = Math.min(1f, left / (float) FADE);
                if (alpha <= 0.02f) {
                    continue;
                }
                // Мягкий Bloom-ореол и яркая сердцевина.
                Glow.beam(a.pos(), b.pos(), 0.05 * thick, (int) (70 * alpha) << 24 | rgb);
                Lines.line(a.pos(), b.pos(), rgb, alpha * 0.9f, 3.5f * thick);
                Lines.line(a.pos(), b.pos(), HandGlow.lighten(rgb), alpha, 1.4f * thick);
            }
        }
        TRAILS.values().removeIf(track -> track.points.isEmpty());
    }
}
