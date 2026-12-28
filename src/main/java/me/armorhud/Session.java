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
        int x = 4;
        int y = context.getScaledWindowHeight() / 2 + 20;
        long seconds = (System.currentTimeMillis() - start) / 1000;

        Ui.panel(context, x, y, WIDTH, HEIGHT, 8, Theme.rgb(), 0.15f);
        context.drawTextWithShadow(client.textRenderer, "Сессия", x + 7, y + 5, Theme.accent());
        row(context, client, x, y + 17, "Время",
            String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60));
        row(context, client, x, y + 28, "Удары", "" + hits);
        row(context, client, x, y + 39, "Смерти", "" + deaths);
        row(context, client, x, y + 50, "Путь", (int) distance + " м");
    }

    private static void row(DrawContext context, MinecraftClient client, int x, int y, String name, String value) {
        context.drawTextWithShadow(client.textRenderer, name, x + 7, y, 0xFFB8B2C2);
        context.drawTextWithShadow(client.textRenderer, value,
            x + WIDTH - 7 - client.textRenderer.getWidth(value), y, Theme.soft());
    }
}
