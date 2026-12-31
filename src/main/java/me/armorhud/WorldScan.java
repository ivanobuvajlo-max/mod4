package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

/** Один обход сущностей за тик для следов стрел и снарядов. */
final class WorldScan {
    private WorldScan() {
    }

    static void tick(MinecraftClient client) {
        long now = System.currentTimeMillis();
        boolean lines = Lines.begin(client, now);
        boolean trails = ProjectileTrail.begin(client, now);
        if (!lines && !trails) {
            return;
        }
        for (Entity entity : client.world.getEntities()) {
            if (lines) {
                Lines.accept(client, entity, now);
            }
            if (trails) {
                ProjectileTrail.accept(entity, now);
            }
        }
    }
}
