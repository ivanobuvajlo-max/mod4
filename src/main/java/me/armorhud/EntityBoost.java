package me.armorhud;

import java.util.Arrays;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Умный буст мобов: дальность отрисовки сущностей, лимит в толпе и тени. */
public final class EntityBoost {
    public static boolean enabled = false;
    public static boolean noShadows = true;
    public static int distance = 48; // блоков
    public static int limit = 80;    // сущностей
    /** Тени выключил мод: значит их нужно вернуть. Хранится в настройках. */
    static boolean restoreShadows = false;

    private static double[] found = new double[512];
    /** Всё, что дальше этого квадрата расстояния, в толпе не рисуется. */
    private static double cutoff = Double.MAX_VALUE;

    private EntityBoost() {
    }

    private static boolean on() {
        return enabled || Ultra.enabled;
    }

    /** Раз в тик: порог для толпы и тени. */
    public static void tick(MinecraftClient client) {
        shadows(client);
        cutoff = Double.MAX_VALUE;
        if (!on() || client.world == null || client.player == null) {
            return;
        }
        double max = (double) distance * distance;
        int count = 0;
        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player || entity instanceof PlayerEntity) {
                continue;
            }
            double d = entity.squaredDistanceTo(client.player);
            if (d > max) {
                continue;
            }
            if (count == found.length) {
                found = Arrays.copyOf(found, count * 2); // только в очень большой толпе
            }
            found[count++] = d;
        }
        if (count > limit) {
            Arrays.sort(found, 0, count);
            cutoff = found[limit - 1];
        }
    }

    private static void shadows(MinecraftClient client) {
        var option = client.options.getEntityShadows();
        if (Perf.lightOff() || on() && (noShadows || Ultra.enabled)) {
            if (option.getValue()) {
                option.setValue(false);
                restoreShadows = true;
                Config.save();
            }
        } else if (restoreShadows) {
            option.setValue(true);
            restoreShadows = false;
            Config.save();
        }
    }

    /** true — сущность можно не рисовать. x, y, z — положение камеры. */
    public static boolean skip(Entity entity, double x, double y, double z) {
        if (!on()) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || entity == client.player || entity == client.getCameraEntity()
                || entity == client.player.getVehicle() || entity instanceof EnderDragonEntity) {
            return false;
        }
        // Игроков лимит толпы не прячет.
        boolean hide = entity.squaredDistanceTo(x, y, z) > (double) distance * distance
            || !(entity instanceof PlayerEntity) && entity.squaredDistanceTo(client.player) > cutoff;
        if (hide) {
            Perf.countSkip();
        }
        return hide;
    }
}
