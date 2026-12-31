package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.MathHelper;

/** Светящийся серп энергии на каждый взмах меча или топора (от первого и третьего лица). */
public class SlashTrail {
    public static boolean enabled = true;

    private static final long LIFE = 340;
    private static final int STEPS = 24;

    private static long born;
    private static float lastSwing;
    private static boolean mirrored;
    private static double cx, cy, cz, rx, rz, ux, uy, uz, fx, fy, fz, radius;

    public static void add(MinecraftClient client) {
        if (!enabled || Ultra.enabled || client.player == null) {
            return;
        }
        var player = client.player;
        float delta = client.getRenderTickCounter().getTickProgress(false);
        float swing = player.getHandSwingProgress(delta);
        boolean started = swing > 0f && (lastSwing <= 0f || swing + 0.3f < lastSwing);
        lastSwing = swing;
        long now = System.currentTimeMillis();
        // При добыче блоков дуга не нужна: топор по дереву мигал бы без остановки.
        boolean mining = client.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult block
            && block.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK;
        if (started && !mining && (player.getMainHandStack().isIn(ItemTags.SWORDS) || player.getMainHandStack().isIn(ItemTags.AXES))) {
            double yaw = Math.toRadians(player.getYaw(delta)), pitch = Math.toRadians(player.getPitch(delta));
            fx = -Math.sin(yaw) * Math.cos(pitch);
            fy = -Math.sin(pitch);
            fz = Math.cos(yaw) * Math.cos(pitch);
            rx = -Math.cos(yaw);
            rz = -Math.sin(yaw);
            ux = -rz * fy;
            uy = rz * fx - rx * fz;
            uz = rx * fy;
            boolean first = client.options.getPerspective().isFirstPerson();
            double ahead = first ? 1.25 : 0.55;
            radius = first ? 0.85 : 1.25;
            cx = MathHelper.lerp((double) delta, player.lastX, player.getX()) + fx * ahead;
            cy = MathHelper.lerp((double) delta, player.lastY, player.getY()) + (first ? 1.45 : 1.15) + fy * ahead;
            cz = MathHelper.lerp((double) delta, player.lastZ, player.getZ()) + fz * ahead;
            mirrored = !mirrored;
            born = now;
        }
        long age = now - born;
        if (age >= LIFE) {
            return;
        }
        double t = age / (double) LIFE;
        double head = 1 - Math.pow(2, -10 * Math.min(1, t * 1.8)); // easeOutExpo
        double tail = 1 - Math.pow(2, -10 * Math.max(0, t - 0.22));
        double fade = 1 - t * t;
        BufferBuilder b = Fx.begin();
        // Перед глазами серп мягче, чтобы не слепил.
        double strength = WeaponGlow.power / 100.0 * (client.options.getPerspective().isFirstPerson() ? 0.6 : 1);
        for (int i = 0; i < STEPS; i++) {
            double k0 = i / (double) STEPS, k1 = (i + 1) / (double) STEPS;
            int rgb = WeaponGlow.color((float) k0);
            // Внешняя кромка белее, внутрь цвет тает.
            layer(b, tail, head, k0, k1, 0.55, 0.92, 0, 0.55 * fade * strength, rgb);
            layer(b, tail, head, k0, k1, 0.92, 1.0, 0.55 * fade * strength, 0.9 * fade * strength, HandGlow.lighten(rgb));
            layer(b, tail, head, k0, k1, 1.0, 1.14, 0.45 * fade * strength, 0, rgb);
        }
        Fx.end(b, Fx.solid());
    }

    /** Кусочек серпа между долями k0..k1 длины; in и out — доли радиуса. */
    private static void layer(BufferBuilder b, double tail, double head, double k0, double k1,
            double in, double out, double kin, double kout, int rgb) {
        point(b, tail, head, k0, in, kin, rgb);
        point(b, tail, head, k0, out, kout, rgb);
        point(b, tail, head, k1, out, kout, rgb);
        point(b, tail, head, k1, in, kin, rgb);
    }

    private static void point(BufferBuilder b, double tail, double head, double k, double part, double light, int rgb) {
        double along = tail + (head - tail) * k;
        double angle = -0.45 + along * 3.6;
        // Серп сужается к хвосту и к самому концу.
        double width = Math.sin(Math.PI * Math.min(1, 0.08 + k * 0.86));
        double r = radius * (1 + (part - 1) * width);
        double side = Math.cos(angle) * r * (mirrored ? -1 : 1);
        double lift = (Math.sin(angle) * 0.3 - 0.28) * r - (along - 0.5) * 0.35;
        double out = Math.sin(angle) * r * 0.35;
        Fx.p(b, cx + rx * side + ux * lift + fx * out, cy + uy * lift + fy * out,
            cz + rz * side + uz * lift + fz * out, rgb, light * k);
    }
}
