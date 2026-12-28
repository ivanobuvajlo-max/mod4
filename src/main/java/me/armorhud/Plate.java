package me.armorhud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

/** Верхняя плашка: название, ник, FPS, пинг или TPS, время. */
public class Plate {
    public static boolean enabled = true;

    private static final int HEIGHT = 16;
    private static final int PADDING = 7;
    private static final int GAP = 11;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static List<String> parts(MinecraftClient client) {
        List<String> parts = new ArrayList<>();
        parts.add("Lumen");
        parts.add(client.getSession().getUsername());
        parts.add(client.getCurrentFps() + " FPS");

        if (client.getServer() != null) {
            // Одиночная игра: считаем TPS по среднему времени тика.
            float millis = client.getServer().getAverageTickTime();
            float tps = Math.min(20f, 1000f / Math.max(1f, millis));
            parts.add(String.format("%.1f TPS", tps));
        } else if (client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) {
                parts.add(entry.getLatency() + " мс");
            }
        }
        parts.add(LocalTime.now().format(TIME));
        return parts;
    }

    public static int width(MinecraftClient client) {
        int width = PADDING * 2 - GAP;
        for (String part : parts(client)) {
            width += client.textRenderer.getWidth(part) + GAP;
        }
        return width;
    }

    public static void draw(DrawContext context, MinecraftClient client) {
        List<String> parts = parts(client);
        int width = width(client);
        int x = (context.getScaledWindowWidth() - width) / 2;
        int y = 2;

        Ui.panel(context, x, y, width, HEIGHT, 8, Theme.rgb(), 0.3f);

        int textX = x + PADDING;
        for (int i = 0; i < parts.size(); i++) {
            String part = parts.get(i);
            int color = i == 0 ? Theme.accent() : Style.text(0xFFFFFFFF);
            context.drawTextWithShadow(client.textRenderer, part, textX, y + 4, color);
            textX += client.textRenderer.getWidth(part) + GAP;

            if (i < parts.size() - 1) {
                // Точка-разделитель цвета темы.
                context.fill(textX - GAP / 2 - 1, y + 7, textX - GAP / 2 + 1, y + 9, Theme.soft());
            }
        }
    }
}
