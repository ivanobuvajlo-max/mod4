package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

/** Светящаяся дуга перед игроком во время удара. */
public class SlashTrail {
    public static boolean enabled = true;

    public static void add(MinecraftClient client) {
        float delta = client.getRenderTickCounter().getTickProgress(false);
        float swing = client.player.getHandSwingProgress(delta);
        if (!enabled || !Glow.enabled || swing <= 0.02f || swing >= 0.98f) {
            return;
        }
        double yaw = Math.toRadians(client.player.getYaw(delta)), pitch = Math.toRadians(client.player.getPitch(delta));
        Vec3d look = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = right.crossProduct(look);
        Vec3d center = client.player.getLerpedPos(delta).add(0, 1.45, 0).add(look.multiply(1.5));
        int rgb = HitParticles.color() & 0xFFFFFF;
        double head = Math.min(1, swing * 1.6), tail = Math.max(0, head - 0.55);
        Vec3d last = null;
        for (int i = 0; i <= 14; i++) {
            double k = tail + (head - tail) * i / 14.0;
            double a = 0.5 + k * 2.3;
            Vec3d p = center.add(right.multiply(Math.cos(a) * 0.95)).add(up.multiply(Math.sin(a) * 0.55 - 0.3));
            if (last != null) {
                int alpha = (int) (210 * (i / 14.0) * (1 - swing));
                Glow.beam(last, p, 0.02 + 0.06 * i / 14.0, alpha << 24 | rgb);
            }
            last = p;
        }
        Glow.star(last, 0.04 * (1 - swing), 0xFF000000 | rgb);
    }
}
