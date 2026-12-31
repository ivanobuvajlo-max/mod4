package me.armorhud;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Линии в мире: путь уже выпущенных стрел и волны от прыжка. */
public class Lines {
    public static final String[] ARROW_NAMES = {"Выкл", "Линия", "Частицы"};
    public static int arrowMode = 1;
    private static boolean failed;

    private static final long LIFE = 10_000; // сколько живёт точка следа, мс
    private static final long FADE = 2_000;  // из них плавное исчезновение
    private static final long WAVE_LIFE = 700;

    private record Point(Vec3d pos, long time) {}
    private record Wave(Vec3d center, long start) {}

    private static final Map<Integer, ArrayDeque<Point>> TRAILS = new HashMap<>();
    private static final List<Wave> WAVES = new ArrayList<>();

    public static void register() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> {
            Glow.clear();
            Solid.clear();
            EffectBloom.begin();
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!failed) {
                try {
                    render();
                    if (mc.player != null) {
                        SlashTrail.add(mc);
                    }
                } catch (IllegalStateException e) {
                    failed = true;
                    e.printStackTrace();
                }
            }
            try {
                Solid.flush();
                Glow.draw();
                Decor.render(mc);
            } catch (IllegalStateException e) {
                Glow.clear();
                e.printStackTrace();
            }
        });
    }

    public static void addWave(Vec3d center, long delay) {
        WAVES.add(new Wave(center, System.currentTimeMillis() + delay));
    }

    /** Начало тика: чистит устаревшее. true — нужен обход сущностей. */
    static boolean begin(MinecraftClient client, long now) {
        if (client.world == null || client.player == null) {
            TRAILS.clear();
            WAVES.clear();
            return false;
        }
        if (arrowMode == 0) {
            TRAILS.clear();
            return false;
        }
        // Чистка и здесь: если отрисовка выключилась, списки всё равно не растут.
        for (ArrayDeque<Point> trail : TRAILS.values()) {
            while (!trail.isEmpty() && now - trail.peekFirst().time() > LIFE) {
                trail.pollFirst();
            }
        }
        TRAILS.values().removeIf(ArrayDeque::isEmpty);
        WAVES.removeIf(wave -> now - wave.start() > WAVE_LIFE);
        return true;
    }

    /** Запоминает, где сейчас летят свои стрелы. Будущий путь не предсказывается. */
    static void accept(MinecraftClient client, Entity entity, long now) {
        if (!(entity instanceof PersistentProjectileEntity arrow) || arrow.getOwner() != client.player
                || arrow.getVelocity().lengthSquared() < 0.05) {
            return;
        }
        Vec3d pos = new Vec3d(arrow.getX(), arrow.getY(), arrow.getZ());
        if (arrowMode == 2) {
            client.world.addParticleClient(
                new net.minecraft.particle.DustParticleEffect(HitParticles.color(), 0.8f),
                pos.x, pos.y, pos.z, 0, 0, 0);
            ParticleGlow.dust(pos.x, pos.y, pos.z, HitParticles.color());
            return;
        }
        ArrayDeque<Point> trail = TRAILS.computeIfAbsent(arrow.getId(), id -> new ArrayDeque<>());
        // Только что выпущенная стрела: начинаем линию от лука.
        if (trail.isEmpty() && arrow.age <= 3) {
            trail.add(new Point(client.player.getEyePos().add(0, -0.15, 0), now));
        }
        Point tail = trail.peekLast();
        if (tail == null || tail.pos().squaredDistanceTo(pos) > 0.0025) {
            trail.addLast(new Point(pos, now));
        }
    }

    private static void render() {
        Effects.render();
        CombatFocus.decor(true); // следы стрел и волны приземления
        try {
            long now = System.currentTimeMillis();
            int rgb = HitParticles.color();

            for (ArrayDeque<Point> trail : TRAILS.values()) {
                trail.removeIf(point -> now - point.time() > LIFE);
                Point previous = null;
                for (Point point : trail) {
                    if (previous != null) {
                        long left = LIFE - (now - point.time());
                        line(previous.pos(), point.pos(), rgb, Math.min(1f, left / (float) FADE), 3f);
                    }
                    previous = point;
                }
            }
            TRAILS.values().removeIf(ArrayDeque::isEmpty);

            WAVES.removeIf(wave -> now - wave.start() > WAVE_LIFE);
            for (Wave wave : WAVES) {
                float progress = (now - wave.start()) / (float) WAVE_LIFE;
                if (progress < 0) {
                    continue;
                }
                // Быстро расширяется и замедляется к краю.
                double radius = 0.3 + 1.5 * (1 - (1 - progress) * (1 - progress));
                Vec3d previous = wave.center().add(radius, 0, 0);
                for (int i = 1; i <= 48; i++) {
                    double a = Math.PI * 2 * i / 48;
                    Vec3d next = wave.center().add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
                    line(previous, next, rgb, 1f - progress, 4f);
                    previous = next;
                }
            }
        } finally {
            CombatFocus.decor(false);
        }
    }

    /**
     * То же по числам. Vec3d создаётся только для линии самой игры (она требует объекты);
     * при включённом бусте вблизи хватает ленты свечения, и объектов нет совсем.
     */
    static void line(double ax, double ay, double az, double bx, double by, double bz,
            int rgb, float alpha, float width) {
        if (Glow.hidden(ax, ay, az, bx, by, bz)) {
            return;
        }
        float solid = Math.max(0f, Math.min(1f, alpha));
        double wide = 0.012 + width * 0.009;
        Glow.beam(ax, ay, az, bx, by, bz, wide, (int) (170 * solid) << 24 | rgb & 0xFFFFFF);
        Glow.haloBeam(ax, ay, az, bx, by, bz, wide, rgb, solid);
        int a = (int) (CombatFocus.scale(solid) * 255);
        if (a > 4 && !(Boost.level() > 0 && Glow.covers(ax, ay, az))) {
            GizmoDrawing.line(new Vec3d(ax, ay, az), new Vec3d(bx, by, bz), a << 24 | rgb, width);
        }
    }

    static void line(Vec3d from, Vec3d to, int rgb, float alpha, float width) {
        if (Glow.hidden(from, to)) {
            return;
        }
        // Сплошная светящаяся лента вдоль линии.
        Glow.beam(from, to, 0.012 + width * 0.009,
            (int) (170 * Math.max(0f, Math.min(1f, alpha))) << 24 | rgb & 0xFFFFFF);
        Glow.haloBeam(from, to, 0.012 + width * 0.009, rgb, Math.max(0f, Math.min(1f, alpha)));
        int a = (int) (CombatFocus.scale(Math.max(0f, Math.min(1f, alpha))) * 255);
        if (a > 4) {
            GizmoDrawing.line(from, to, a << 24 | rgb, width);
        }
    }

    static void clear() {
        TRAILS.clear();
        WAVES.clear();
    }
}
