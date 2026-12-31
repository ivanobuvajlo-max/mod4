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
    public static boolean enabled = false; // водяной знак уже показывает то же самое

    private static final int HEIGHT = 16;
    private static final int PADDING = 7;
    private static final int GAP = 11;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static final List<String> PARTS = new ArrayList<>(5);
    private static final Memo FPS = new Memo(), TPS = new Memo(), PING = new Memo(), CLOCK = new Memo();

    private static List<String> parts(MinecraftClient client) {
        PARTS.clear();
        PARTS.add("Lumen");
        PARTS.add(client.getSession().getUsername());
        if (FPS.stale(client.getCurrentFps())) {
            FPS.text = client.getCurrentFps() + " FPS";
        }
        PARTS.add(FPS.text);

        if (client.getServer() != null) {
            // Одиночная игра: считаем TPS по среднему времени тика.
            float millis = client.getServer().getAverageTickTime();
            float tps = Math.min(20f, 1000f / Math.max(1f, millis));
            int tenths = Math.round(tps * 10);
            if (TPS.stale(tenths)) {
                TPS.text = tenths / 10f + " TPS";
            }
            PARTS.add(TPS.text);
        } else if (client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) {
                if (PING.stale(entry.getLatency())) {
                    PING.text = entry.getLatency() + " мс";
                }
                PARTS.add(PING.text);
            }
        }
        if (CLOCK.stale(System.currentTimeMillis() / 1000)) {
            CLOCK.text = LocalTime.now().format(TIME);
        }
        PARTS.add(CLOCK.text);
        return PARTS;
    }

    public static int width(MinecraftClient client) {
        int width = PADDING * 2 - GAP;
        for (String part : parts(client)) {
            width += Txt.width(Fonts.get(), part) + GAP;
        }
        return width;
    }

    /** Плашка уходит на строку ниже, если водяной знак занимает верх по центру. */
    static int top(MinecraftClient client, int width) {
        int left = (client.getWindow().getScaledWidth() - width) / 2;
        return Watermark.enabled && left < Watermark.width(client) + 8 ? 22 : 2;
    }

    public static void draw(DrawContext context, MinecraftClient client) {
        int width = width(client); // заодно собирает PARTS — один раз за кадр
        List<String> parts = PARTS;
        int x = (context.getScaledWindowWidth() - width) / 2;
        int y = top(client, width);

        Ui.panel(context, x, y, width, HEIGHT, 8, Theme.rgb(), 0.3f);

        int textX = x + PADDING;
        for (int i = 0; i < parts.size(); i++) {
            String part = parts.get(i);
            int color = i == 0 ? Theme.accent() : Style.text(0xFFFFFFFF);
            Txt.draw(context, Fonts.of(context), part, textX, y + 4, color);
            textX += Txt.width(Fonts.get(), part) + GAP;

            if (i < parts.size() - 1) {
                // Точка-разделитель цвета темы.
                context.fill(textX - GAP / 2 - 1, y + 7, textX - GAP / 2 + 1, y + 9, Theme.soft());
            }
        }
    }
}
