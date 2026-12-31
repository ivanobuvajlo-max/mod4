package me.armorhud;

import me.armorhud.core.ThemeEngine;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.world.World;

/** Цветные частицы вокруг цели при ударе. Только визуал. */
public class HitParticles {
    public static final String[] COLOR_NAMES = {"Фиолетовые", "Розовые", "Голубые", "Золотые", "Как тема", "Палитра"};
    private static final int[] COLORS = {0xB34DFF, 0xFF4DA6, 0x3DE0FF, 0xFFC933};

    /** Выбранный цвет эффектов (RGB). */
    public static int color() {
        if (palette()) {
            return ThemeEngine.primaryColor() & 0xFFFFFF;
        }
        return Config.particleColor == COLORS.length ? Theme.rgb() : COLORS[Config.particleColor];
    }

    static boolean palette() {
        return Config.particleColor == COLORS.length + 1;
    }

    /** Светлый акцент: второй цвет палитры или осветлённый основной. */
    static int light() {
        return palette() ? ThemeEngine.secondaryColor() & 0xFFFFFF : HandGlow.lighten(color());
    }

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) {
                if (entity instanceof LivingEntity) {
                    CombatFocus.hit();
                }
                Session.addHit();
                if (entity instanceof LivingEntity living && hitKind(player) == HitSparks.CRIT) {
                    TargetCard.crit(living);
                }
                if (DamageNumbers.enabled && entity instanceof LivingEntity living) {
                    DamageNumbers.hit(living, hitKind(player) == HitSparks.CRIT);
                }
                Cosmetics.onHit(entity, hitKind(player));
                Bubbles.add(entity.getBoundingBox().getCenter());
            }
            if (world.isClient() && Config.particles) {
                int kind = hitKind(player);
                HitSparks.glints(entity, kind);
                HitFx.hit(entity, kind);
                if (HitSparks.style == HitSparks.STYLES.length - 1) {
                    spawn(world, entity, kind);
                } else {
                    HitSparks.burst(entity, kind);
                }
            }
            // PASS: удар обрабатывается игрой как обычно.
            return ActionResult.PASS;
        });
    }

    /** Слабый спам-клик, полный удар или крит. */
    private static int hitKind(PlayerEntity player) {
        if (player.getAttackCooldownProgress(0.5f) < 0.8f) {
            return HitSparks.WEAK;
        }
        return isCrit(player) ? HitSparks.CRIT : HitSparks.NORMAL;
    }

    /** Клиентская оценка крита: падение, полный замах, без спринта/воды/транспорта. */
    private static boolean isCrit(PlayerEntity player) {
        return player.fallDistance > 0.0f && !player.isOnGround() && !player.isTouchingWater()
            && !player.hasVehicle() && !player.isSprinting() && !player.isClimbing()
            && player.getAttackCooldownProgress(0.5f) > 0.9f;
    }

    private static void spawn(World world, Entity target, int kind) {
        int rgb = kind == HitSparks.CRIT ? HitSparks.critColor() : color();
        DustParticleEffect dust = new DustParticleEffect(rgb, kind == HitSparks.WEAK ? 0.7f : 1.2f);
        int count = kind == HitSparks.WEAK ? 3 : HitSparks.amount + (kind == HitSparks.CRIT ? 8 : 0);
        for (int i = 0; i < count; i++) {
            double x = target.getX() + (Math.random() - 0.5) * 1.4;
            double y = target.getY() + Math.random() * target.getHeight();
            double z = target.getZ() + (Math.random() - 0.5) * 1.4;
            world.addParticleClient(dust, x, y, z, 0, 0, 0);
            ParticleGlow.dust(x, y, z, rgb);
        }
    }
}
