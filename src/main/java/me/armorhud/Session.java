package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Карточка статистики с момента входа в мир. */
public class Session {
    public static boolean enabled = false;
    public static final int WIDTH = 104;
    public static final int HEIGHT = 62;

    private static long start;
    private static int hits;
    private static int deaths;
    private static double distance;
    private static double lastX;
    private static double lastZ;
    private static boolean inWorld;
    private static boolean wasDead;

    public static void addHit() {
        hits++;
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            if (client.world == null) {
                inWorld = false;
            }
            return;
        }
        double x = client.player.getX();
        double z = client.player.getZ();

        if (!inWorld) {
            // Новый вход в мир: счётчики с нуля.
            inWorld = true;
            start = System.currentTimeMillis();
            hits = 0;
            deaths = 0;
            distance = 0;
        } else {
            double step = Math.hypot(x - lastX, z - lastZ);
            if (step < 8) { // большие скачки — это телепорт, их не считаем
                distance += step;
            }
        }
        lastX = x;
        lastZ = z;

        boolean dead = client.player.isDead();
        if (dead && !wasDead) {
            deaths++;
        }
        wasDead = dead;
    }

    public static void draw(DrawContext context, MinecraftClient client) {
        int x = HudRenderer.sessionLeft(client, context.getScaledWindowHeight());
        int y = context.getScaledWindowHeight() / 2 + 20;
        long seconds = (System.currentTimeMillis() - start) / 1000;

        Ui.panel(context, x, y, WIDTH, HEIGHT, 8, Theme.rgb(), 0.15f);
        Txt.draw(context, Fonts.of(context), "Сессия", x + 7, y + 5, Theme.accent());
        row(context, client, x, y + 17, "Время",
            clock(seconds));
        row(context, client, x, y + 28, "Удары", number(HITS, hits, ""));
        row(context, client, x, y + 39, "Смерти", number(DEATHS, deaths, ""));
        row(context, client, x, y + 50, "Путь", number(PATH, (int) distance, " м"));
    }

    private static final Memo CLOCK = new Memo(), HITS = new Memo(), DEATHS = new Memo(), PATH = new Memo();

    private static String clock(long seconds) {
        if (CLOCK.stale(seconds)) {
            CLOCK.text = String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
        }
        return CLOCK.text;
    }

    private static String number(Memo memo, int value, String suffix) {
        if (memo.stale(value)) {
            memo.text = value + suffix;
        }
        return memo.text;
    }

    private static void row(DrawContext context, MinecraftClient client, int x, int y, String name, String value) {
        Txt.draw(context, Fonts.of(context), name, x + 7, y, 0xFFB8B2C2);
        Txt.draw(context, Fonts.of(context), value,
            x + WIDTH - 7 - Txt.width(Fonts.get(), value), y, Theme.soft());
    }
}
