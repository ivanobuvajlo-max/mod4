package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.util.math.Vec3d;

/**
 * Свои 3D-пылинки для Light Dust и Fog Dust. Частицы лежат в готовых массивах
 * (пул без мусора), живут в координатах мира, плавно появляются, покачиваются и гаснут.
 * Рисуются вместе со свечением одним вызовом, режим смешивания — сложение.
 */
final class DustField {
    private static final class Pool {
        final double[] x, y, z;
        final float[] age, life, phase, seed;
        int count;

        Pool(int max) {
            x = new double[max];
            y = new double[max];
            z = new double[max];
            age = new float[max];
            life = new float[max];
            phase = new float[max];
            seed = new float[max];
        }
    }

    private static final Pool LIGHT = new Pool(180);
    private static final Pool FOG = new Pool(600);
    private static final double LIGHT_RADIUS = 12, LIGHT_HEIGHT = 7;

    private static Object world;
    private static long last = System.nanoTime();
    private static int random = 0x2545F491;
    private static double time;
    private static double camX, camY, camZ, centerX, centerY, centerZ;

    private DustField() {
    }

    /** Быстрое случайное число 0..1 без объектов. */
    private static float next() {
        random ^= random << 13;
        random ^= random >>> 17;
        random ^= random << 5;
        return (random >>> 8) / (float) (1 << 24);
    }

    static boolean active() {
        return LIGHT.count > 0 || FOG.count > 0;
    }

    static void update(MinecraftClient client) {
        if (!LightDust.enabled && !Fog.dust) {
            LIGHT.count = 0;
            FOG.count = 0;
            world = null;
            return;
        }
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1_000_000_000f);
        last = now;
        if (client.world == null || client.player == null) {
            LIGHT.count = 0;
            FOG.count = 0;
            world = null;
            return;
        }
        if (client.isPaused()) {
            dt = 0f; // на паузе пылинки замирают
        }
        if (world != client.world) {
            world = client.world;
            LIGHT.count = 0;
            FOG.count = 0;
        }
        time = (time + dt) % 3600.0;
        float delta = client.getRenderTickCounter().getTickProgress(false);
        Vec3d pos = client.player.getLerpedPos(delta);
        centerX = pos.x;
        centerY = pos.y;
        centerZ = pos.z;
        Vec3d cam = ((me.armorhud.mixin.CameraAccessor) client.gameRenderer.getCamera()).armorhud$pos();
        camX = cam.x;
        camY = cam.y;
        camZ = cam.z;

        int light = !LightDust.enabled || Boost.level() == 3 ? 0
            : Polish.lite() ? LightDust.amount / 3 : LightDust.amount;
        if (Ultra.enabled) {
            light = Math.min(light, Ultra.DUST_LIMIT);
        }
        step(LIGHT, light, dt, LIGHT_RADIUS, -LIGHT_HEIGHT + 1.6, LIGHT_HEIGHT + 1.6,
            LightDust.style == 2 ? -0.45 : LightDust.style == 3 ? -0.3 : 0.06);

        int fog = !Fog.dust ? 0 : Math.min(600, Fog.dustAmount * 16);
        if (Polish.lite()) {
            fog /= 2;
        }
        if (Ultra.enabled) {
            fog = Math.min(fog, Ultra.DUST_LIMIT - light); // всего не больше 40
        }
        double fall = switch (Fog.dustType) {
            case 1 -> 0.02;
            case 2 -> -0.45;
            case 3 -> -0.35;
            case 4 -> 0.25;
            default -> -0.1;
        };
        step(FOG, fog, dt, Fog.dustRadius, -0.5, 8, fall);
    }

    private static void step(Pool pool, int wanted, float dt, double radius, double low, double high, double fall) {
        wanted = Math.max(0, Math.min(wanted, pool.age.length));
        while (pool.count < wanted) {
            spawn(pool, pool.count, radius, low, high);
            // При включении частицы уже разного возраста, а не вспыхивают разом.
            pool.age[pool.count] = next() * pool.life[pool.count];
            pool.count++;
        }
        pool.count = Math.min(pool.count, wanted);
        for (int i = 0; i < pool.count; i++) {
            pool.age[i] += dt;
            pool.y[i] += fall * (0.6 + pool.seed[i]) * dt;
            double dx = pool.x[i] - centerX, dy = pool.y[i] - centerY, dz = pool.z[i] - centerZ;
            if (pool.age[i] >= pool.life[i] || Math.abs(dx) > radius || Math.abs(dz) > radius
                    || dy < low - 1 || dy > high + 1) {
                spawn(pool, i, radius, low, high);
            }
        }
    }

    private static void spawn(Pool pool, int i, double radius, double low, double high) {
        pool.x[i] = centerX + (next() * 2 - 1) * radius;
        pool.y[i] = centerY + low + next() * (high - low);
        pool.z[i] = centerZ + (next() * 2 - 1) * radius;
        pool.age[i] = 0f;
        pool.life[i] = 4f + next() * 5f;
        pool.phase[i] = next() * 6.2831853f;
        pool.seed[i] = next();
    }

    static void emit(BufferBuilder b) {
        emit(b, LIGHT, false, LIGHT_RADIUS);
        emit(b, FOG, true, Fog.dustRadius);
    }

    private static void emit(BufferBuilder b, Pool pool, boolean fog, double radius) {
        // Размер, яркость и ореол берутся из настроек Particle Bloom.
        float scale = 0.7f + ParticleGlow.radius * 0.15f;
        float power = ParticleGlow.intensity / 120f * CombatFocus.alpha();
        boolean halo = ParticleGlow.enabled && !Polish.lite();
        int style = fog ? Fog.dustType : LightDust.style;
        int theme = HitParticles.color();
        float sway = style == 1 ? 0.9f : 0.4f;

        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        float fx = (float) (-Math.sin(yaw) * Math.cos(pitch)), fy = (float) -Math.sin(pitch),
            fz = (float) (Math.cos(yaw) * Math.cos(pitch));

        for (int i = 0; i < pool.count; i++) {
            float phase = pool.phase[i], seed = pool.seed[i];
            double wx = pool.x[i] + Math.sin(time * 0.5 + phase) * sway;
            double wy = pool.y[i] + Math.sin(time * 0.8 + phase * 2) * 0.15;
            double wz = pool.z[i] + Math.cos(time * 0.4 + phase * 3) * sway;
            float x = (float) (wx - camX), y = (float) (wy - camY), z = (float) (wz - camZ);
            float distance = (float) Math.sqrt(x * x + y * y + z * z);
            if (distance < 1.4f || distance > 48f) {
                continue; // слишком близко или слишком далеко
            }
            if (x * fx + y * fy + z * fz < distance * 0.2f - 0.5f) {
                continue; // вне угла обзора
            }
            float age = pool.age[i] / pool.life[i];
            float edge = (float) (Math.max(Math.abs(pool.x[i] - centerX), Math.abs(pool.z[i] - centerZ)) / radius);
            float fade = me.armorhud.render.AnimationEngine.easeInOutQuad(age / 0.25f)
                * me.armorhud.render.AnimationEngine.easeInOutQuad((1f - age) / 0.35f)
                * Math.min(1f, (1f - edge) * 4f) * Math.min(1f, (distance - 1.4f) / 1.5f);
            float twinkle = 0.65f + 0.35f * (float) Math.sin(time * (1.5 + 2 * seed) + phase);
            int alpha = (int) Math.min(255f, 230f * fade * twinkle * power);
            if (alpha < 4) {
                continue;
            }
            float size = (0.012f + 0.035f * seed * seed) * scale;
            int rgb = fog ? fogColor(style) : lightColor(style, seed, phase, theme);
            if (style == 2) { // лепесток кружится на лету
                Glow.turned(b, x, y, z, size * 4.5f, size * 1.8f, (float) (time * 2 % 6.2831853) + phase,
                    alpha << 24 | rgb);
                continue;
            }
            if (halo) {
                Glow.turned(b, x, y, z, size * 9f, size * 9f, 0f, (alpha / 7) << 24 | rgb);
            }
            Glow.turned(b, x, y, z, size * 4f, size * 4f, 0f, (alpha * 2 / 3) << 24 | rgb);
            Glow.turned(b, x, y, z, size * 1.3f, size * 1.3f, 0f, alpha << 24 | Solid.mix(rgb, 0xFFFFFF, 0.6));
            if (!fog && seed > 0.84f) { // часть частиц искрится тонкими лучами
                Glow.turned(b, x, y, z, size * 8f, size * 0.5f, 0f, (alpha / 2) << 24 | rgb);
                Glow.turned(b, x, y, z, size * 0.5f, size * 8f, 0f, (alpha / 2) << 24 | rgb);
            }
        }
    }

    private static int fogColor(int type) {
        return switch (type) {
            case 1 -> 0xD8FF6A;
            case 2 -> 0xFFA6CF;
            case 3 -> 0xE8F4FF;
            case 4 -> 0x5AD8FF;
            default -> 0xB8BCC8;
        };
    }

    private static int lightColor(int style, float seed, float phase, int theme) {
        return switch (style) {
            case 1 -> 0xD8FF6A;
            case 2 -> seed < 0.33f ? 0xFFD6EA : 0xFF8FC4;
            case 3 -> 0xE8F4FF;
            case 4 -> java.awt.Color.HSBtoRGB((float) ((0.5 + 0.35 * seed + time * 0.03) % 1.0), 0.35f, 1f) & 0xFFFFFF;
            default -> phase < 2f ? 0xFFFFFF : theme;
        };
    }

    static void forgetWorld() {
        world = null;
    }
}
