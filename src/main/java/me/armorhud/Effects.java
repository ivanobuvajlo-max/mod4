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
            ParticleGlow.clear();
            ProjectileTrail.clear();
            return;
        }
        CombatFocus.decor(true);
        // Запись глубины задаётся самим RenderPipeline слоя; в 1.21.11 RenderSystem.depthMask нет.
        try {
            renderAll(client);
        } finally {
            CombatFocus.decor(false);
        }
    }

    private static void renderAll(MinecraftClient client) {
        if (Glow.on() && !client.options.getPerspective().isFirstPerson()) {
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
        CombatFocus.decor(false); // боевые эффекты и небо не гаснут
        DynamicLight.render(client);
        HitSparks.render();
        HitFx.render();
        Hitboxes.render(client, client.getRenderTickCounter().getTickProgress(false));
        TargetMarker.world(client, client.getRenderTickCounter().getTickProgress(false));
        if (SunsetSky.active()) {
            // панорама рисуется в проходе неба
        } else {
            DeepSky.render(client, client.getRenderTickCounter().getTickProgress(false));
        }
        Aurora.render(client, client.getRenderTickCounter().getTickProgress(false));
        CombatFocus.decor(true);

        Cosmetics.render(client, client.getRenderTickCounter().getTickProgress(false));
        Trail.render(client, client.getRenderTickCounter().getTickProgress(false));
        ProjectileTrail.render();
        CombatFocus.decor(false);
        ParticleGlow.render();
        CombatFocus.decor(true);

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
        // Floating halo above the head: two counter-rotating, softly pulsing rings.
        Vec3d halo = feet.add(0, 2.08 + 0.045 * Math.sin(time * 2.0), 0);
        for (int ring = 0; ring < 2; ring++) {
            double radius = ring == 0 ? 0.34 : 0.43;
            double phase = time * (ring == 0 ? 0.75 : -0.48) + ring * 0.7;
            for (int i = 0; i < 32; i++) {
                double a = phase + Math.PI * 2 * i / 32.0;
                double b = phase + Math.PI * 2 * (i + 1) / 32.0;
                Vec3d p1 = halo.add(Math.cos(a) * radius, ring == 0 ? 0.035 : -0.035, Math.sin(a) * radius);
                Vec3d p2 = halo.add(Math.cos(b) * radius, ring == 0 ? 0.035 : -0.035, Math.sin(b) * radius);
                Lines.line(p1, p2, Glow.flow(rgb, i / 32.0 + ring * 0.3), 0.72f, 2.2f);
            }
        }
        // Six rune-like angular glyphs underfoot, rotating as one subtle magic seal.
        Vec3d seal = feet.add(0, 0.055, 0);
        double rotation = -time * 0.32;
        for (int glyph = 0; glyph < 6; glyph++) {
            double a = rotation + glyph * Math.PI / 3.0;
            Vec3d p1 = seal.add(Math.cos(a) * 0.52, 0, Math.sin(a) * 0.52);
            Vec3d p2 = seal.add(Math.cos(a + 0.19) * 0.68, 0, Math.sin(a + 0.19) * 0.68);
            Vec3d p3 = seal.add(Math.cos(a + 0.38) * 0.52, 0, Math.sin(a + 0.38) * 0.52);
            Lines.line(p1, p2, Glow.flow(rgb, glyph / 6.0), 0.68f, 2.0f);
            Lines.line(p2, p3, Glow.flow(rgb, glyph / 6.0 + 0.12), 0.68f, 2.0f);
            Glow.add(p2, 0.025, 0xA0000000 | (rgb & 0xFFFFFF));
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
