package me.armorhud;

import net.minecraft.client.MinecraftClient;

/** Своё время суток только на вашем экране: сервер и другие игроки его не видят. */
public final class TimeChanger {
    public static final String[] NAMES = {"Выкл", "Рассвет", "День", "Закат", "Вечер", "Ночь"};
    private static final long[] TICKS = {0, 23_200, 6_000, 12_300, 13_200, 18_000};
    public static final int SUNSET = 3;
    public static int mode = 0;

    /** Последнее настоящее время из пакета сервера; -1 — ещё не приходило. */
    private static long serverTime = -1;
    private static boolean serverTicks = true;
    private static int applied;

    private TimeChanger() {
    }

    /** Из миксина: запоминает настоящее время и отдаёт то, что увидит клиент. Номер дня сохраняется. */
    public static long fromServer(long timeOfDay) {
        serverTime = timeOfDay;
        return mode == 0 ? timeOfDay : Math.floorDiv(timeOfDay, 24_000L) * 24_000L + TICKS[mode];
    }

    public static boolean ticking(boolean tickTimeOfDay) {
        serverTicks = tickTimeOfDay;
        return mode == 0 && tickTimeOfDay;
    }

    /** Настоящее время мира — для HUD, пока подмена включена. */
    static long real(long shown) {
        return mode == 0 || serverTime < 0 ? shown : serverTime;
    }

    /** Раз в тик: смена режима видна сразу, не дожидаясь пакета сервера. */
    static void tick(MinecraftClient client) {
        if (client.world == null) {
            serverTime = -1; // время прошлого мира не переносится в следующий
            return;
        }
        if (mode == applied || serverTime < 0) {
            return;
        }
        applied = mode;
        client.world.setTime(client.world.getTime(), serverTime, serverTicks); // проходит через миксин
    }
}
