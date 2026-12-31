package me.armorhud;

import net.minecraft.client.util.Pool;

/**
 * Общий пул буферов постобработки. С ObjectAllocator.TRIVIAL игра создавала и удаляла
 * все промежуточные буферы Bloom, отражений и размытия КАЖДЫЙ кадр. Пул держит их
 * и отдаёт повторно; после смены разрешения старые освобождаются сами через 3 кадра.
 */
public final class PostPool {
    public static final Pool POOL = new Pool(3);

    private PostPool() {
    }

    public static void endFrame() {
        POOL.decrementLifespan();
    }

    public static void release() {
        POOL.clear();
    }
}
