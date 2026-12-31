package me.armorhud.core;

import me.armorhud.Decor;
import me.armorhud.WorldCache;
import me.armorhud.core.motion.SpringPetPhysics;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;

/** Точка входа рендера. */
public final class VisualCore {
    private static boolean initialized;

    private VisualCore() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        WorldRenderEvents.START_MAIN.register(context -> {
            if (!Decor.wanted()) { // спутник выключен: ни матриц, ни физики
                SpringPetPhysics.reset();
                return;
            }
            MinecraftClient client = MinecraftClient.getInstance();
            FrameContext.update(client);
            SpringPetPhysics.update(client);
        });
        // DISCONNECT может прийти из сетевого потока, а буферы видеокарты освобождаются только в игровом.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            SpringPetPhysics.reset();
            WorldCache.disconnect();
        }));
        // END_MAIN: мир и прозрачные блоки уже нарисованы, рука и HUD ещё нет.
        WorldRenderEvents.END_MAIN.register(context -> {
            if (Decor.trailActive()) {
                Decor.drawTrail(MinecraftClient.getInstance());
            }
        });
    }
}
