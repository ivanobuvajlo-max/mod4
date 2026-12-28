package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Эффекты вокруг игрока. Крылья и пузыри лежат в отдельных файлах. */
public class Effects {
    public static boolean aura = false;

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) {
            Bubbles.clear();
            HitSparks.clear();
            return;
        }
        if (Glow.enabled && !client.options.getPerspective().isFirstPerson()) {
            Vec3d body = client.player.getLerpedPos(client.getRenderTickCounter().getTickProgress(false));
            double pulse = 1 + 0.08 * Math.sin(System.currentTimeMillis() / 420.0);
            for (int i = 0; i < 7; i++) {
                Glow.add(body.add(0, 0.2 + i * 0.27, 0), 0.24 * pulse, 48 << 24 | HitParticles.color() & 0xFFFFFF);
            }
        }
        int rgb = HitParticles.color();
        Bubbles.render();
        JumpWave.render();
        KillFx.render();
        HitSparks.render();
        if (SunsetSky.active()) {
            // панорама рисуется в проходе неба
        } else {
            DeepSky.render(client, client.getRenderTickCounter().getTickProgress(false));
        }
        LightDust.render(client, client.getRenderTickCounter().getTickProgress(false));
        Aurora.render(client, client.getRenderTickCounter().getTickProgress(false));
        TargetMarker.render(client, client.getRenderTickCounter().getTickProgress(false));
        Aura.render(client, client.getRenderTickCounter().getTickProgress(false));

        Cosmetics.render(client, client.getRenderTickCounter().getTickProgress(false));
        Trail.render(client, client.getRenderTickCounter().getTickProgress(false));

        PlayerGlow.render(client, client.getRenderTickCounter().getTickProgress(false));

        ClientPlayerEntity player = client.player;
        if (player.isInvisible() || player.isSpectator()) {
            return;
        }
        // Положение между тиками, чтобы эффекты не дёргались.
        float delta = client.getRenderTickCounter().getTickProgress(false);
        Vec3d feet = player.getLerpedPos(delta);
        Ambient.render(feet);

        if (aura) {
            renderAura(feet, rgb);
        }
        // От первого лица крылья не видны, а в полёте и плавании поза другая.
        if (Wings.style != 0 && !client.options.getPerspective().isFirstPerson()
                && !player.isGliding() && !player.isSwimming()) {
            float yaw = MathHelper.lerpAngleDegrees(delta, player.lastBodyYaw, player.bodyYaw);
            Wings.render(player, feet.add(0, player.isSneaking() ? 1.0 : 1.25, 0), Math.toRadians(yaw));
        }
    }

    /** Два пунктирных кольца, вращающихся в разные стороны. */
    private static void renderAura(Vec3d feet, int rgb) {
        double time = System.currentTimeMillis() / 900.0;
        Vec3d center = feet.add(0, 0.04, 0);
        // Светящиеся искры поднимаются по спирали вокруг игрока.
        for (int i = 0; i < 28; i++) {
            double k = (time * 0.22 + i / 28.0) % 1.0;
            double a = time * 1.3 + i * 2.399963;
            Vec3d at = center.add(Math.cos(a) * 0.7, k * 2.1, Math.sin(a) * 0.7);
            Glow.add(at, 0.035 + 0.03 * Math.sin(Math.PI * k), (int) (255 * Math.sin(Math.PI * k)) << 24 | rgb);
        }
        for (int i = 0; i < 24; i += 2) {
            arc(center, 0.75, time + Math.PI * 2 * i / 24, Math.PI * 2 / 18, rgb, 0.9f);
            arc(center, 0.55, -time + Math.PI * 2 * i / 24, Math.PI * 2 / 30, rgb, 0.5f);
        }
    }

    private static void arc(Vec3d center, double radius, double from, double length, int rgb, float alpha) {
        Vec3d previous = center.add(Math.cos(from) * radius, 0, Math.sin(from) * radius);
        for (int i = 1; i <= 3; i++) {
            double a = from + length * i / 3;
            Vec3d next = center.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            Lines.line(previous, next, rgb, alpha, 3f);
            previous = next;
        }
    }
}
