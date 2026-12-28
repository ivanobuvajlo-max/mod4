package me.armorhud;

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

    private static final Map<Integer, List<Point>> TRAILS = new HashMap<>();
    private static final List<Wave> WAVES = new ArrayList<>();

    public static void register() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> {
            if (failed) {
                return;
            }
            try {
                Glow.clear();
                render();
                var mc = net.minecraft.client.MinecraftClient.getInstance();
                if (mc.player != null) {
                    SlashTrail.add(mc);
                }
                Glow.draw();
            } catch (IllegalStateException e) {
                // Если игра не принимает линии в этот момент, отключаем их, а не роняем игру.
                failed = true;
                e.printStackTrace();
            }
        });
    }

    public static void addWave(Vec3d center, long delay) {
        WAVES.add(new Wave(center, System.currentTimeMillis() + delay));
    }

    /** Запоминает, где сейчас летят свои стрелы. Будущий путь не предсказывается. */
    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            TRAILS.clear();
            WAVES.clear();
            return;
        }
        if (arrowMode == 0) {
            TRAILS.clear();
            return;
        }
        long now = System.currentTimeMillis();
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof PersistentProjectileEntity arrow) || arrow.getOwner() != client.player
                    || arrow.getVelocity().lengthSquared() < 0.05) {
                continue;
            }
            Vec3d pos = new Vec3d(arrow.getX(), arrow.getY(), arrow.getZ());
            if (arrowMode == 2) {
                client.world.addParticleClient(
                    new net.minecraft.particle.DustParticleEffect(HitParticles.color(), 0.8f),
                    pos.x, pos.y, pos.z, 0, 0, 0);
                continue;
            }
            List<Point> trail = TRAILS.computeIfAbsent(arrow.getId(), id -> new ArrayList<>());
            // Только что выпущенная стрела: начинаем линию от лука.
            if (trail.isEmpty() && arrow.age <= 3) {
                trail.add(new Point(client.player.getEyePos().add(0, -0.15, 0), now));
            }
            trail.add(new Point(pos, now));
        }
    }

    private static void render() {
        Effects.render();

        long now = System.currentTimeMillis();
        int rgb = HitParticles.color();

        for (List<Point> trail : TRAILS.values()) {
            trail.removeIf(point -> now - point.time() > LIFE);
            for (int i = 1; i < trail.size(); i++) {
                long left = LIFE - (now - trail.get(i).time());
                float alpha = Math.min(1f, left / (float) FADE);
                line(trail.get(i - 1).pos(), trail.get(i).pos(), rgb, alpha, 3f);
            }
        }
        TRAILS.values().removeIf(List::isEmpty);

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
    }

    static void line(Vec3d from, Vec3d to, int rgb, float alpha, float width) {
        // Сплошная светящаяся лента вдоль линии.
        Glow.beam(from, to, 0.012 + width * 0.009,
            (int) (170 * Math.max(0f, Math.min(1f, alpha))) << 24 | rgb & 0xFFFFFF);
        int a = (int) (Math.max(0f, Math.min(1f, alpha)) * 255);
        if (a > 4) {
            GizmoDrawing.line(from, to, a << 24 | rgb, width);
        }
    }
}
