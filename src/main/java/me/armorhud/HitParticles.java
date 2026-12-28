package me.armorhud;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.world.World;

/** Цветные частицы вокруг цели при ударе. Только визуал. */
public class HitParticles {
    public static final String[] COLOR_NAMES = {"Фиолетовые", "Розовые", "Голубые", "Золотые", "Как тема"};
    private static final int[] COLORS = {0xB34DFF, 0xFF4DA6, 0x3DE0FF, 0xFFC933};
    private static final int COUNT = 30;

    /** Выбранный цвет эффектов (RGB). */
    public static int color() {
        return Config.particleColor == COLORS.length ? Theme.rgb() : COLORS[Config.particleColor];
    }

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) {
                Session.addHit();
                Cosmetics.onHit(entity);
                Bubbles.add(entity.getBoundingBox().getCenter());
            }
            if (world.isClient() && Config.particles) {
                if (HitSparks.style == HitSparks.STYLES.length - 1) {
                    spawn(world, entity);
                } else {
                    HitSparks.burst(entity);
                }
            }
            // PASS: удар обрабатывается игрой как обычно.
            return ActionResult.PASS;
        });
    }

    private static void spawn(World world, Entity target) {
        DustParticleEffect dust = new DustParticleEffect(color(), 1.2f);

        for (int i = 0; i < COUNT; i++) {
            double x = target.getX() + (Math.random() - 0.5) * 1.4;
            double y = target.getY() + Math.random() * target.getHeight();
            double z = target.getZ() + (Math.random() - 0.5) * 1.4;
            world.addParticleClient(dust, x, y, z, 0, 0, 0);
        }
    }
}
