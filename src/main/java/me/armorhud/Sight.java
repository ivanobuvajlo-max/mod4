package me.armorhud;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

/** Общий кэш проверки «видно ли сущность»: один луч на сущность за тик для всех модулей. */
final class Sight {
    private static final long LIFE = 50; // мс

    private static final class Seen {
        long time;
        boolean visible;
    }

    // Слабые ключи: записи об ушедших и умерших сущностях удаляет сборщик мусора.
    private static final Map<Entity, Seen> CACHE = new WeakHashMap<>();

    private Sight() {
    }

    static boolean canSee(MinecraftClient client, Entity entity) {
        long now = System.currentTimeMillis();
        Seen seen = CACHE.get(entity);
        if (seen == null) {
            seen = new Seen();
            CACHE.put(entity, seen);
        } else if (now - seen.time < LIFE) {
            return seen.visible;
        }
        seen.time = now;
        seen.visible = client.player.canSee(entity);
        return seen.visible;
    }

    static void clear() {
        CACHE.clear();
    }
}
