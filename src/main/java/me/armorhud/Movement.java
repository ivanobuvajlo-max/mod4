package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

/** Эффекты прыжка: несколько вариантов на выбор. */
public class Movement {
    public static final String[] JUMP_NAMES = {"Выкл", "Волна", "Двойная волна", "Кольцо", "Спираль", "Искры"};

    public static int jumpEffect = 0;
    private static boolean wasOnGround;

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null || client.isPaused()) {
            return;
        }
        boolean onGround = client.player.isOnGround();
        if (wasOnGround && !onGround && !CombatFocus.active() && client.player.getVelocity().y > 0) {
            jump(client);
        }
        wasOnGround = onGround;
    }

    private static void jump(MinecraftClient client) {
        double x = client.player.getX();
        double y = client.player.getY() + 0.05;
        double z = client.player.getZ();
        DustParticleEffect dust = new DustParticleEffect(HitParticles.color(), 0.8f);

        switch (jumpEffect) {
            case 1 -> Lines.addWave(new Vec3d(x, y, z), 0);
            case 2 -> {
                Lines.addWave(new Vec3d(x, y, z), 0);
                Lines.addWave(new Vec3d(x, y, z), 180); // вторая чуть позже
            }
            case 3 -> {
                for (int i = 0; i < 32; i++) {
                    double a = Math.PI * 2 * i / 32;
                    client.world.addParticleClient(dust, x + Math.cos(a) * 0.8, y, z + Math.sin(a) * 0.8, 0, 0, 0);
                    ParticleGlow.dust(x + Math.cos(a) * 0.8, y, z + Math.sin(a) * 0.8, HitParticles.color());
                }
            }
            case 4 -> {
                for (int i = 0; i < 48; i++) {
                    double a = Math.PI * 4 * i / 48;
                    client.world.addParticleClient(dust, x + Math.cos(a) * 0.7, y + i / 40.0,
                        z + Math.sin(a) * 0.7, 0, 0, 0);
                    ParticleGlow.dust(x + Math.cos(a) * 0.7, y + i / 40.0, z + Math.sin(a) * 0.7, HitParticles.color());
                }
            }
            case 5 -> {
                for (int i = 0; i < 14; i++) {
                    double a = Math.random() * Math.PI * 2;
                    client.world.addParticleClient(ParticleTypes.END_ROD, x, y, z,
                        Math.cos(a) * 0.12, 0.02, Math.sin(a) * 0.12);
                }
            }
            default -> {
            }
        }
    }
}
