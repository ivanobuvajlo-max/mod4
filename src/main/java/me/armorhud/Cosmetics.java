package me.armorhud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Шляпа, нимб, погода, круг приземления, хитмаркер и эффект убийства. Только визуал. */
public class Cosmetics {
    public static final String[] KILL_NAMES = {"Выкл", "Молния", "Взрыв", "Души", "Разлом", "Вихрь душ", "Печать", "Шторм"};

    public static boolean hat = false;
    public static int killEffect = 0;
    public static final String[] WEATHER_NAMES = {"Выкл", "Снег", "Сакура", "Светлячки"};
    public static int weather = 0;
    public static boolean halo = false;
    public static boolean landing = false;
    public static boolean hitmarker = false;

    private static final long FLAKE_LIFE = 3_000;
    private static final long MARKER_LIFE = 250;
    private record Flake(Vec3d origin, long born, double phase, int type) {}
    private static final List<Flake> FLAKES = new ArrayList<>();
    private static long markedAt;
    private static boolean airborne;
    private static double peak;

    private static final long HIT_MEMORY = 5_000; // смерть засчитывается, если били недавно
    private static final long BOLT_LIFE = 450;

    private record Hit(LivingEntity entity, long time) {}
    private record Bolt(List<Vec3d> points, long start) {}

    private static final Map<Integer, Hit> HITS = new HashMap<>();
    private static final List<Bolt> BOLTS = new ArrayList<>();

    public static void onHit(Entity entity, int kind) {
        markedAt = System.currentTimeMillis();
        if (entity instanceof LivingEntity) {
            Sounds.playHit(kind);
        }
        if ((killEffect != 0 || Sounds.kill != 0) && entity instanceof LivingEntity living) {
            HITS.put(living.getId(), new Hit(living, System.currentTimeMillis()));
        }
    }

    /** Раз в тик: копит шлейф и ждёт смерти тех, кого ударили. */
    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            Trail.clear();
            HITS.clear();
            BOLTS.clear();
            FLAKES.clear();
            airborne = false;
            return;
        }
        long now = System.currentTimeMillis();

        ClientPlayerEntity player = client.player;
        tickLanding(player);
        tickWeather(client.world, player, now);

        var iterator = HITS.values().iterator();
        while (iterator.hasNext()) {
            Hit hit = iterator.next();
            if (hit.entity().isDead()) {
                kill(client, hit.entity());
                iterator.remove();
            } else if (hit.entity().isRemoved() && now - hit.time() < 500
                    && hit.entity().squaredDistanceTo(client.player) < 64) {
                // Сервер убрал моба сразу после удара, не прислав смерть: считаем убийством.
                kill(client, hit.entity());
                iterator.remove();
            } else if (hit.entity().isRemoved() || now - hit.time() > HIT_MEMORY) {
                iterator.remove();
            }
        }
    }

    /** Чем выше падали, тем больше волн: от 1 до 3. */
    private static void tickLanding(ClientPlayerEntity player) {
        if (player.isGliding() || player.isTouchingWater() || player.isSpectator() || player.getAbilities().flying) {
            airborne = false;
            return;
        }
        double y = player.getY();
        if (!player.isOnGround()) {
            peak = airborne ? Math.max(peak, y) : y;
            airborne = true;
            return;
        }
        double fall = airborne ? peak - y : 0;
        airborne = false;
        if (!landing || fall < 1.5) { // обычный прыжок не считается
            return;
        }
        int waves = fall < 4 ? 1 : fall < 10 ? 2 : 3;
        for (int i = 0; i < waves; i++) {
            Lines.addWave(new Vec3d(player.getX(), y + 0.05, player.getZ()), i * 150L);
        }
    }

    private static void tickWeather(ClientWorld world, ClientPlayerEntity player, long now) {
        FLAKES.removeIf(flake -> now - flake.born() > FLAKE_LIFE || flake.type() != weather);
        if (weather == 0 || Boost.level() == 3) { // на максимуме погоды нет
            return;
        }
        // Снег и лепестки не идут в пещерах и под крышей.
        BlockPos head = BlockPos.ofFloored(player.getX(), player.getY() + 2, player.getZ());
        if (weather != 3 && !world.isSkyVisible(head)) {
            return;
        }
        int amount = Polish.lite() ? 1 : 2;
        for (int i = 0; i < amount; i++) {
            double up = weather == 3 ? Math.random() * 2.5 : 2 + Math.random() * 3;
            Vec3d origin = new Vec3d(player.getX() + (Math.random() - 0.5) * 16, player.getY() + up,
                player.getZ() + (Math.random() - 0.5) * 16);
            FLAKES.add(new Flake(origin, now, Math.random() * Math.PI * 2, weather));
        }
    }

    /** Положение считается по времени, поэтому движение плавное при любом FPS. */
    private static void drawWeather(long now) {
        for (Flake flake : FLAKES) {
            double t = (now - flake.born()) / 1000.0;
            float alpha = (float) Math.max(0, Math.sin(Math.PI * Math.min(1.0, (now - flake.born()) / (double) FLAKE_LIFE)));
            double fall = flake.type() == 1 ? 1.0 : flake.type() == 2 ? 0.6 : 0;
            double sway = flake.type() == 1 ? 0.15 : 0.45;
            double px = flake.origin().x + Math.sin(t * 2 + flake.phase()) * sway;
            double py = flake.origin().y + (flake.type() == 3 ? Math.sin(t * 3 + flake.phase()) * 0.3 : -fall * t);
            double pz = flake.origin().z + Math.cos(t * 1.7 + flake.phase()) * sway;
            int rgb = flake.type() == 1 ? 0xFFFFFF : flake.type() == 2 ? 0xFF9DC8 : 0xD8FF5A;
            // Мягкая круглая точка с ореолом вместо короткой чёрточки.
            double r = flake.type() == 2 ? 0.05 : 0.035;
            spark(px, py, pz, r * 2.4, (int) (50 * alpha) << 24 | rgb);
            spark(px, py, pz, r, (int) (235 * alpha) << 24 | rgb);
        }
    }

    public static final String[] HALO_NAMES = {"Ангел", "Корона света", "Орбита"};
    public static int haloStyle = 1;
    public static final String[] HAT_NAMES = {"Коническая", "Ведьмина", "Корона"};
    public static int hatStyle = 0;

    // Переиспользуемые точки (по три числа) и таблицы углов: кадр не создаёт объектов.
    private static final double[] P = new double[8 * 3];
    private static final double[] COS36 = new double[37], SIN36 = new double[37];
    private static final double[] COS32 = new double[33], SIN32 = new double[33];

    static {
        for (int i = 0; i <= 36; i++) {
            COS36[i] = Math.cos(Math.PI * 2 * i / 36);
            SIN36[i] = Math.sin(Math.PI * 2 * i / 36);
        }
        for (int i = 0; i <= 32; i++) {
            COS32[i] = Math.cos(Math.PI * 2 * i / 32);
            SIN32[i] = Math.sin(Math.PI * 2 * i / 32);
        }
    }

    private static double neckX, neckY, neckZ, yawCos, yawSin, pitchCos, pitchSin;

    /** Переводит точку «вправо, вверх, вперёд» от шеи в мир и кладёт в P[slot]. */
    private static void at(int slot, double right, double up, double forward) {
        double tilted = up * pitchSin + forward * pitchCos;
        int i = slot * 3;
        P[i] = neckX + right * yawCos - tilted * yawSin;
        P[i + 1] = neckY + up * pitchCos - forward * pitchSin;
        P[i + 2] = neckZ + right * yawSin + tilted * yawCos;
    }

    /** Светящаяся точка из P[slot]. Vec3d нужны только для запасного рисунка при выключенном свечении. */
    private static void spark(double x, double y, double z, double r, int argb) {
        if ((argb >>> 24) < 4 || Glow.add(x, y, z, r, argb)) {
            return;
        }
        var camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        TargetMarker.dot(new Vec3d(x, y, z), new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw)),
            new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch)), r, argb);
    }

    /** Объёмное кольцо: плоская лента и стенка, по которым бежит блик. */
    private static void ring(double up, double radius, double width, double thick,
                             int dark, int light, double phase, float alpha) {
        double inner = radius - width;
        for (int i = 0; i < 36; i++) {
            double a = Math.PI * 2 * i / 36;
            int rgb = Solid.mix(dark, light, Math.pow((1 + Math.cos(a - phase)) / 2, 3));
            at(0, COS36[i] * radius, up, SIN36[i] * radius);
            at(1, COS36[i + 1] * radius, up, SIN36[i + 1] * radius);
            at(2, COS36[i + 1] * inner, up, SIN36[i + 1] * inner);
            at(3, COS36[i] * inner, up, SIN36[i] * inner);
            at(4, COS36[i + 1] * radius, up + thick, SIN36[i + 1] * radius);
            at(5, COS36[i] * radius, up + thick, SIN36[i] * radius);
            Solid.face(P, 0, 1, 2, 3, rgb, alpha);
            if (thick > 0) { // у плоских дисков стенки нет
                Solid.face(P, 0, 1, 4, 5, Solid.mix(rgb, 0xFFFFFF, 0.25), alpha);
            }
        }
    }

    private static void crystal(double angle, double radius, double up, double size, int rgb) {
        double x = Math.cos(angle) * radius, z = Math.sin(angle) * radius;
        double sx = -Math.sin(angle) * size * 0.45, sz = Math.cos(angle) * size * 0.45;
        at(0, x, up + size, z); // верх
        at(1, x, up - size, z); // низ
        at(2, x - sx, up, z - sz);
        at(3, x + sx, up, z + sz);
        at(4, x * 1.12, up, z * 1.12);
        Solid.face(P, 0, 2, 4, 4, Solid.mix(rgb, 0xFFFFFF, 0.7), 1f);
        Solid.face(P, 0, 4, 3, 3, Solid.mix(rgb, 0xFFFFFF, 0.35), 1f);
        Solid.face(P, 1, 2, 4, 4, rgb, 1f);
        Solid.face(P, 1, 4, 3, 3, Solid.mix(rgb, 0x000000, 0.3), 1f);
    }

    private static void drawHalo(double up) {
        double t = System.currentTimeMillis() % 3_600_000 / 1000.0;
        int base = haloStyle == 0 ? 0xFFC83C : HitParticles.color();
        int light = Solid.mix(base, 0xFFFFFF, 0.8);
        double pulse = 0.5 + 0.5 * Math.sin(t * 3);
        // Сначала непрозрачные части, потом прозрачные диски свечения: так они не перекрывают друг друга.
        ring(up, 0.33, 0.055, 0.035, base, 0xFFFFFF, t * 3.5, 1f);
        if (haloStyle == 1) { // лучи растут и опадают волной по кругу
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * 2 * i / 10 + t * 0.7;
                double len = 0.07 + 0.08 * (0.5 + 0.5 * Math.sin(t * 4 + i * 1.9));
                at(0, Math.cos(a - 0.14) * 0.33, up + 0.035, Math.sin(a - 0.14) * 0.33);
                at(1, Math.cos(a) * 0.36, up + len + 0.035, Math.sin(a) * 0.36);
                at(2, Math.cos(a + 0.14) * 0.33, up + 0.035, Math.sin(a + 0.14) * 0.33);
                Solid.face(P, 0, 1, 1, 2, Solid.mix(base, 0xFFFFFF, 0.45), 0.92f);
            }
        } else if (haloStyle == 2) { // кристаллы на орбите и второе кольцо навстречу
            ring(up + 0.09, 0.22, 0.02, 0.012, base, 0xFFFFFF, -t * 4, 0.9f);
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 2 * i - t * 1.6;
                crystal(a, 0.48, up + Math.sin(t * 2 + i * 1.6) * 0.06, 0.075, base);
            }
        }
        // мягкое свечение: два прозрачных диска разной ширины
        ring(up - 0.004, 0.43, 0.20, 0, base, base, 0, (float) (0.10 + 0.06 * pulse));
        ring(up - 0.008, 0.39, 0.12, 0, base, light, t * 2, 0.20f);
        // искры поднимаются от кольца и гаснут
        for (int i = 0; i < 14; i++) {
            double life = (t * (0.5 + 0.4 * Solid.noise(i, 1)) + Solid.noise(i, 2)) % 1;
            double a = Solid.noise(i, 3) * Math.PI * 2 + t * 0.5;
            at(0, Math.cos(a) * 0.34, up + life * 0.32, Math.sin(a) * 0.34);
            double size = 0.018 * Math.sin(Math.PI * life);
            spark(P[0], P[1], P[2], size * 2.6, (int) (60 * (1 - life)) << 24 | base);
            spark(P[0], P[1], P[2], size, (int) (255 * (1 - life)) << 24 | light);
        }
    }

    /** Крестик у прицела после удара. */
    public static void drawHitmarker(DrawContext context) {
        long age = System.currentTimeMillis() - markedAt;
        if (!hitmarker || age >= MARKER_LIFE) {
            return;
        }
        int color = (int) (255 * (1 - age / (double) MARKER_LIFE)) << 24 | 0xFFFFFF;
        int x = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() / 2;
        for (int i = 4; i < 8; i++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    context.fill(x + sx * i, y + sy * i, x + sx * i + 1, y + sy * i + 1, color);
                }
            }
        }
    }

    private static void kill(MinecraftClient client, LivingEntity target) {
        double x = target.getX();
        double y = target.getY();
        double z = target.getZ();
        DustParticleEffect dust = new DustParticleEffect(HitParticles.color(), 1.4f);
        Sounds.play(Sounds.kill);

        if (killEffect >= 4) {
            KillFx.add(new Vec3d(x, y, z), target.getHeight(), killEffect - 4);
        }

        switch (killEffect) {
            case 1 -> {
                // Ломаная сверху вниз. Это линии, настоящая молния не создаётся.
                List<Vec3d> points = new ArrayList<>();
                for (int i = 0; i <= 12; i++) {
                    double spread = i == 0 ? 0 : 0.7;
                    points.add(new Vec3d(x + (Math.random() - 0.5) * spread, y + i * 0.75,
                        z + (Math.random() - 0.5) * spread));
                }
                BOLTS.add(new Bolt(points, System.currentTimeMillis()));
                Lines.addWave(new Vec3d(x, y + 0.05, z), 0);
            }
            case 2 -> {
                double middle = y + target.getHeight() / 2;
                for (int i = 0; i < 40; i++) {
                    double a = Math.random() * Math.PI * 2;
                    double up = Math.random() * 2 - 1;
                    double side = Math.sqrt(1 - up * up) * 0.25;
                    client.world.addParticleClient(ParticleTypes.END_ROD, x, middle, z,
                        Math.cos(a) * side, up * 0.25, Math.sin(a) * side);
                }
                Lines.addWave(new Vec3d(x, y + 0.05, z), 0);
            }
            case 3 -> {
                for (int i = 0; i < 60; i++) {
                    double a = Math.PI * 6 * i / 60;
                    client.world.addParticleClient(dust, x + Math.cos(a) * 0.6, y + i / 20.0,
                        z + Math.sin(a) * 0.6, 0, 0, 0);
                    ParticleGlow.dust(x + Math.cos(a) * 0.6, y + i / 20.0, z + Math.sin(a) * 0.6, HitParticles.color());
                }
            }
            default -> {
            }
        }
    }

    /** Вызывается каждый кадр. */
    public static void render(MinecraftClient client, float delta) {
        ClientPlayerEntity player = client.player;
        long now = System.currentTimeMillis();
        int rgb = HitParticles.color();

        BOLTS.removeIf(bolt -> now - bolt.start() > BOLT_LIFE);
        for (Bolt bolt : BOLTS) {
            float alpha = 1f - (now - bolt.start()) / (float) BOLT_LIFE;
            for (int i = 1; i < bolt.points().size(); i++) {
                Lines.line(bolt.points().get(i - 1), bolt.points().get(i), rgb, alpha * 0.5f, 9f);
                Lines.line(bolt.points().get(i - 1), bolt.points().get(i), 0xFFFFFF, alpha, 3f);
            }
        }

        drawWeather(now);

        if (player.isInvisible() || player.isSpectator()) {
            return;
        }
        // От первого лица шляпа и шлейф только мешали бы обзору.
        if (client.options.getPerspective().isFirstPerson()) {
            return;
        }
        Vec3d feet = player.getLerpedPos(delta);

        // Точка у шеи, вокруг которой голова поворачивается.
        neckX = feet.x;
        neckY = feet.y + player.getHeight() - 0.375;
        neckZ = feet.z;
        double headYaw = Math.toRadians(player.getYaw()), headPitch = Math.toRadians(player.getPitch());
        yawCos = Math.cos(headYaw);
        yawSin = Math.sin(headYaw);
        pitchCos = Math.cos(headPitch);
        pitchSin = Math.sin(headPitch);

        if (hat && !player.isGliding() && !player.isSwimming()) {
            drawHat();
        }
        if (halo && !player.isGliding() && !player.isSwimming()) {
            double tall = hatStyle == 1 ? 0.75 : hatStyle == 0 ? 0.55 : 0.4;
            double lift = (hat ? tall : 0.25) + Math.sin(now / 400.0) * 0.04;
            drawHalo(0.375 + lift);
        }
    }

    /** Переводит точку «вправо, вверх, вперёд» от шеи в мир с учётом поворота и наклона головы. */


    /** Поверхность вращения: пояс между двумя окружностями, со светом с одной стороны. */
    private static void band(double r1, double y1, double back1, double r2, double y2, double back2,
                             int rgb, double glintAngle) {
        for (int i = 0; i < 32; i++) {
            double mid = Math.PI * 2 * (i + 0.5) / 32;
            double lit = 0.5 + 0.5 * Math.cos(mid - 2.2);
            int color = Solid.mix(Solid.mix(rgb, 0x000000, 0.45), rgb, lit);
            double glint = Math.pow(Math.max(0, Math.cos(mid - glintAngle)), 14);
            color = Solid.mix(color, 0xFFFFFF, glint * 0.55);
            at(0, COS32[i] * r1, y1, SIN32[i] * r1 - back1);
            at(1, COS32[i + 1] * r1, y1, SIN32[i + 1] * r1 - back1);
            at(2, COS32[i + 1] * r2, y2, SIN32[i + 1] * r2 - back2);
            at(3, COS32[i] * r2, y2, SIN32[i] * r2 - back2);
            Solid.face(P, 0, 1, 2, 3, color, 1f);
        }
    }

    private static final double[] WITCH_R = {0.29, 0.26, 0.20, 0.14, 0.085, 0.01};
    private static final double[] WITCH_Y = {0.02, 0.12, 0.28, 0.42, 0.53, 0.56};
    private static final double[] WITCH_BACK = {0, 0, 0.02, 0.07, 0.17, 0.29};

    private static void drawHat() {
        double t = System.currentTimeMillis() % 3_600_000 / 1000.0;
        int theme = HitParticles.color();
        int gold = 0xF2C14E;
        double glint = t * 1.8;
        double brim = 0.385;
        if (hatStyle == 0) { // коническая: ступени соломы, цветная лента и кисточка
            int straw = 0xC9A05A;
            for (int i = 0; i < 6; i++) {
                double p = i / 6.0, q = (i + 1) / 6.0;
                int rgb = i == 3 ? theme : i % 2 == 0 ? straw : Solid.mix(straw, 0x000000, 0.14);
                band(0.62 * (1 - p) + 0.02, brim + 0.34 * Math.pow(p, 1.15), 0,
                    0.62 * (1 - q) + 0.02, brim + 0.34 * Math.pow(q, 1.15), 0, rgb, glint);
            }
            band(0.645, brim - 0.018, 0, 0.62, brim, 0, gold, glint);
            double sway = Math.sin(t * 2.4) * 0.03;
            at(0, 0.6, brim - 0.02, 0);
            at(1, 0.6 + sway, brim - 0.2, 0);
            Lines.line(P[0], P[1], P[2], P[3], P[4], P[5], theme, 1f, 3f);
            crystal(Math.atan2(0, 0.6 + sway), 0.6 + sway, brim - 0.24, 0.045, theme);
        } else if (hatStyle == 1) { // ведьмина: широкие поля, изогнутый кончик и пряжка
            int cloth = Solid.mix(theme, 0x0C0818, 0.72);
            band(0.58, brim - 0.015, 0, 0.29, brim + 0.025, 0, cloth, glint);
            band(0.595, brim - 0.02, 0, 0.58, brim - 0.015, 0, theme, glint);
            for (int i = 0; i < 5; i++) {
                band(WITCH_R[i], brim + WITCH_Y[i], WITCH_BACK[i], WITCH_R[i + 1], brim + WITCH_Y[i + 1], WITCH_BACK[i + 1],
                    i == 0 ? theme : cloth, glint);
            }
            crystal(Math.PI / 2, 0.29, brim + 0.075, 0.055, gold);
            crystal(0, 0.01, brim + 0.55 + Math.sin(t * 3) * 0.02, 0.04, gold);
        } else { // корона: обод, зубцы и камни
            double r = 0.31, low = brim - 0.02, high = brim + 0.09;
            band(r, low, 0, r, high, 0, gold, glint);
            band(r + 0.012, low, 0, r + 0.012, low + 0.025, 0, 0xFFE9A8, glint);
            for (int i = 0; i < 8; i++) {
                double a = Math.PI / 4 * i;
                double tall = i % 2 == 0 ? 0.15 : 0.09;
                at(0, Math.cos(a - 0.3) * r, high, Math.sin(a - 0.3) * r);
                at(1, Math.cos(a) * r, high + tall, Math.sin(a) * r);
                at(2, Math.cos(a + 0.3) * r, high, Math.sin(a + 0.3) * r);
                Solid.face(P, 0, 1, 1, 2, Solid.mix(gold, 0xFFFFFF, 0.2), 1f);
                crystal(a, r + 0.015, low + 0.055, 0.03, i % 2 == 0 ? theme : 0xE0304A);
            }
        }
    }

    private static int mix(int a, int b, float part) {
        int r = (int) (((a >> 16) & 255) * (1 - part) + ((b >> 16) & 255) * part);
        int g = (int) (((a >> 8) & 255) * (1 - part) + ((b >> 8) & 255) * part);
        int bl = (int) ((a & 255) * (1 - part) + (b & 255) * part);
        return r << 16 | g << 8 | bl;
    }

    static void clear() {
        HITS.clear();
        BOLTS.clear();
        FLAKES.clear();
        airborne = false;
    }
}
