package me.armorhud;

import java.util.function.Predicate;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.CampfireBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/** «Ускорение рендера мира»: листва, дальний дым и анимация жидкостей и огня. */
public final class WorldBoost {
    public static boolean enabled = false;
    private static final int NEAR = 24; // блоков

    /** Читается потоками сборки чанков. */
    public static volatile boolean cullLeaves;
    /** Рядом нет воды, лавы и огня: их анимацию можно не считать. */
    public static boolean freezeFluids;
    private static int scanIn;

    private static final Predicate<BlockState> ANIMATED = state -> !state.getFluidState().isEmpty()
        || state.getBlock() instanceof AbstractFireBlock || state.getBlock() instanceof CampfireBlock;

    private WorldBoost() {
    }

    public static boolean on() {
        return enabled || Ultra.enabled;
    }

    public static void tick(MinecraftClient client) {
        boolean want = on();
        if (want != cullLeaves) {
            cullLeaves = want;
            if (client.world != null) {
                client.worldRenderer.reload(); // грани листвы запечены в чанки
            }
        }
        if (!want || client.world == null || client.player == null) {
            freezeFluids = false;
            scanIn = 0;
            return;
        }
        if (--scanIn <= 0) {
            scanIn = 10; // два раза в секунду
            freezeFluids = !client.player.isOnFire() && !animatedNearby(client);
        }
    }

    /** Проверяет только палитры секций вокруг игрока, без обхода блоков. */
    private static boolean animatedNearby(MinecraftClient client) {
        int x = client.player.getBlockX(), z = client.player.getBlockZ();
        int y = (int) Math.floor(client.player.getY());
        for (int cx = x - NEAR >> 4; cx <= x + NEAR >> 4; cx++) {
            for (int cz = z - NEAR >> 4; cz <= z + NEAR >> 4; cz++) {
                WorldChunk chunk = client.world.getChunk(cx, cz);
                ChunkSection[] sections = chunk.getSectionArray();
                int from = Math.max(0, client.world.getSectionIndex(y - NEAR));
                int to = Math.min(sections.length - 1, client.world.getSectionIndex(y + NEAR));
                for (int i = from; i <= to; i++) {
                    if (!sections[i].isEmpty() && sections[i].hasAny(ANIMATED)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** true — дальний дым или частицу портала можно не создавать. */
    public static boolean blocksParticle(ParticleType<?> type, double x, double y, double z) {
        if (!on() || type != ParticleTypes.CAMPFIRE_COSY_SMOKE && type != ParticleTypes.CAMPFIRE_SIGNAL_SMOKE
                && type != ParticleTypes.SMOKE && type != ParticleTypes.LARGE_SMOKE
                && type != ParticleTypes.WHITE_SMOKE && type != ParticleTypes.PORTAL
                && type != ParticleTypes.REVERSE_PORTAL) {
            return false;
        }
        var player = MinecraftClient.getInstance().player;
        return player != null && player.squaredDistanceTo(x, y, z) > (double) NEAR * NEAR;
    }
}
