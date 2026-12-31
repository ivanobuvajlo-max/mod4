package me.armorhud;

import net.minecraft.client.MinecraftClient;

/** Быстрый свет, быстрые частицы, очистка памяти и строка статистики. */
public final class Perf {
    public static boolean fastLight = false;
    public static boolean fastParticles = false;
    public static boolean memoryCleaner = true;
    /** Мягкое освещение выключил мод: значит его нужно вернуть. Хранится в настройках. */
    static boolean restoreAo = false;

    public static final int PARTICLE_MAX_AGE = 20; // тиков
    private static final long GC_PAUSE = 30_000;
    public static final int TOTAL = 10;

    private static Object lastWorld;
    private static long gcAt;
    private static int skipped, skippedPerFrame, ticks;
    private static final Memo STATS = new Memo();

    private Perf() {
    }

    public static boolean lightOff() {
        return fastLight || Ultra.enabled;
    }

    public static boolean particlesFast() {
        return fastParticles || Ultra.enabled;
    }

    /** Отсечение сообщает, что объект не будет нарисован. */
    static void countSkip() {
        skipped++;
    }

    public static void tick(MinecraftClient client) {
        smoothLight(client);
        if (++ticks >= 20) {
            skippedPerFrame = Math.round(skipped / (float) Math.max(1, client.getCurrentFps()));
            skipped = 0;
            ticks = 0;
        }
        if (client.world != lastWorld) {
            boolean left = lastWorld != null;
            lastWorld = client.world;
            if (left && memoryCleaner) {
                clean();
            }
        }
    }

    private static void smoothLight(MinecraftClient client) {
        var option = client.options.getAo();
        if (lightOff()) {
            if (option.getValue()) {
                option.setValue(false); // игра сама перестроит чанки
                restoreAo = true;
                Config.save();
            }
        } else if (restoreAo) {
            option.setValue(true);
            restoreAo = false;
            Config.save();
        }
    }

    /**
     * Сброс кэшей мода и ссылок на старый мир: из-за одной такой ссылки он целиком
     * оставался бы в памяти. Текстуры самой игры не трогаем — ими управляет она.
     */
    private static void clean() {
        WorldCache.clear();
        WorldCache.release();
        long now = System.currentTimeMillis();
        if (now - gcAt > GC_PAUSE) {
            gcAt = now;
            System.gc(); // в этот момент идёт экран загрузки или меню, пауза незаметна
        }
    }

    static int active() {
        boolean[] on = {
            EntityBoost.enabled || Ultra.enabled,
            RenderBoost.blockEntities || Ultra.enabled,
            RenderBoost.glintOff(),
            RenderBoost.particles(),
            RenderBoost.simpleFire,
            lightOff(),
            particlesFast(),
            memoryCleaner,
            SpawnBoost.on(),
            WorldBoost.on(),
        };
        int count = 0;
        for (boolean value : on) {
            count += value ? 1 : 0;
        }
        return count;
    }

    static String stats() {
        int count = active();
        if (STATS.stale(count << 1 | (Lang.russian ? 1 : 0), skippedPerFrame)) {
            STATS.text = Lang.russian
                ? "Активно бустеров: " + count + "/" + TOTAL + " · скрыто ≈" + skippedPerFrame + "/кадр"
                : "Boosters: " + count + "/" + TOTAL + " · skipped ≈" + skippedPerFrame + "/frame";
        }
        return STATS.text;
    }
}
