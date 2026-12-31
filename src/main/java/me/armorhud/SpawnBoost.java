package me.armorhud;

import java.util.Arrays;
import java.util.List;
import me.armorhud.mixin.CameraAccessor;
import me.armorhud.render.CircleLut;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Оптимизация спавна и игроков: лимит толпы, лёгкие слои, быстрые ники и отсечение голограмм. */
public final class SpawnBoost {
    public static final int MIN_LIMIT = 10, MAX_LIMIT = 100;
    public static boolean enabled = false;
    public static int limit = 25; // игроков

    private static final double LAYERS = 9 * 9;      // дальше — без плаща, элитр, бликов и 2-го слоя
    private static final double CROWD = 25 * 25;     // радиус подсчёта толпы для ников
    private static final int CROWD_COUNT = 15;
    private static final double NAMES = 16 * 16;     // в толпе дальше этого ники скрыты
    private static final double HOLOGRAMS = 14 * 14;

    /** Буфер расстояний живёт всё время: в тике ничего не выделяется. */
    private static double[] found = new double[256];
    private static double cutoff = Double.MAX_VALUE;
    private static boolean crowded;

    /** Ставятся миксинами только на время одного вызова отрисовки. */
    public static boolean armorGlintOff, drawingLabel;

    private SpawnBoost() {
    }

    public static boolean on() {
        return enabled || Ultra.enabled;
    }

    /** Раз в тик: порог расстояния для лимита игроков и признак толпы. */
    public static void tick(MinecraftClient client) {
        cutoff = Double.MAX_VALUE;
        crowded = false;
        if (!on() || client.world == null || client.player == null) {
            return;
        }
        List<AbstractClientPlayerEntity> players = client.world.getPlayers();
        int count = 0, near = 0;
        for (int i = 0, size = players.size(); i < size; i++) {
            AbstractClientPlayerEntity other = players.get(i);
            if (other == client.player || other.isSpectator()) {
                continue;
            }
            double d = other.squaredDistanceTo(client.player);
            if (d <= CROWD) {
                near++;
            }
            if (count == found.length) {
                found = Arrays.copyOf(found, count * 2); // только когда толпа впервые переросла буфер
            }
            found[count++] = d;
        }
        crowded = near > CROWD_COUNT;
        if (count > limit) {
            Arrays.sort(found, 0, count);
            cutoff = found[limit - 1];
        }
    }

    /** true — сущность можно не рисовать. x, y, z — положение камеры. */
    public static boolean skip(Entity entity, double x, double y, double z) {
        if (!on()) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || entity == client.player || entity == client.getCameraEntity()) {
            return false;
        }
        boolean hide = false;
        if (entity instanceof PlayerEntity) {
            hide = entity != client.player.getVehicle() && entity.squaredDistanceTo(client.player) > cutoff;
        } else if (entity instanceof ArmorStandEntity && entity.isInvisible()
                && entity.isCustomNameVisible() && entity.getCustomName() != null) {
            hide = entity.squaredDistanceTo(x, y, z) > HOLOGRAMS || behind(client, entity, x, y, z);
        }
        if (hide) {
            Perf.countSkip();
        }
        return hide;
    }

    private static boolean behind(MinecraftClient client, Entity entity, double x, double y, double z) {
        var camera = client.gameRenderer.getCamera();
        // Позиция камеры берётся тем же путём, что и в RenderBoost.
        Vec3d eye = ((CameraAccessor) camera).armorhud$pos();
        double dx = entity.getX() - eye.x, dy = entity.getY() + 1 - eye.y, dz = entity.getZ() - eye.z;
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        double cp = CircleLut.cos(pitch);
        double ahead = -CircleLut.sin(yaw) * cp * dx - CircleLut.sin(pitch) * dy + CircleLut.cos(yaw) * cp * dz;
        return ahead < -1;
    }

    /** true — это другой игрок дальше порога: тяжёлые слои ему не нужны. */
    public static boolean farPlayer(Object state) {
        if (!on() || !(state instanceof PlayerEntityRenderState player)
                || player.squaredDistanceToCamera <= LAYERS) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player == null || player.id != client.player.getId();
    }

    /** true — в толпе этот ник скрыт совсем. */
    public static boolean hideName(double squaredDistance) {
        return crowded && on() && squaredDistance > NAMES;
    }

    /** true — надпись над головой рисуется без подложки. */
    public static boolean flatLabels() {
        return crowded && on();
    }
}
