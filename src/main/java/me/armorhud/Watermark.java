package me.armorhud;

import me.armorhud.core.ThemeEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

/** Плашка «Lumen · FPS · пинг · сервер». Строки собираются заново только когда меняются значения. */
public final class Watermark {
    public static boolean enabled = true;
    public static boolean compact = false; // без адреса сервера
    static final int HEIGHT = 16;
    private static final int GAP = 9, PAD = 6;

    private static final String[] PARTS = {"Lumen", "", "", ""};
    private static final int[] WIDTHS = new int[4];
    private static int fps = -1, ping = -1, width = 100;
    private static String server, address = "";
    private static boolean russian, shownCompact;
    private static int parts = 4;
    private static Object font;

    private Watermark() {
    }

    /** На сколько пикселей сдвинуть вниз левые блоки HUD, чтобы плашка их не накрывала. */
    static int offset() {
        return enabled ? HEIGHT + 3 : 0;
    }

    static int width(MinecraftClient client) {
        int nowFps = client.getCurrentFps();
        int nowPing = 0;
        if (client.player != null && client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            nowPing = entry == null ? 0 : entry.getLatency();
        }
        var entry = client.getCurrentServerEntry();
        String nowServer = entry == null ? null : entry.address;
        var nowFont = Fonts.get();
        if (nowFps != fps || nowPing != ping || nowServer != server || russian != Lang.russian || nowFont != font
                || compact != shownCompact
                || address.isEmpty()) {
            fps = nowFps;
            ping = nowPing;
            server = nowServer;
            russian = Lang.russian;
            font = nowFont;
            shownCompact = compact;
            parts = compact ? PARTS.length - 1 : PARTS.length;
            address = nowServer != null ? nowServer : russian ? "Одиночная игра" : "Singleplayer";
            PARTS[1] = fps + " FPS";
            PARTS[2] = ping + (russian ? " мс" : " ms");
            PARTS[3] = address;
            width = PAD * 2 + GAP * (parts - 1);
            for (int i = 0; i < parts; i++) {
                WIDTHS[i] = nowFont.getWidth(PARTS[i]);
                width += WIDTHS[i];
            }
        }
        return width;
    }

    static void draw(DrawContext c, MinecraftClient client) {
        int w = width(client);
        int x = 4, y = 4;
        MenuStyle.hud(c, x, y, w, HEIGHT, 6);
        // Градиентная полоска сверху и слабое свечение под ней.
        int from = ThemeEngine.primaryColor(), to = ThemeEngine.secondaryColor();
        int span = w - 10;
        for (int i = 0; i < span; i += 4) {
            int rgb = Solid.mix(from & 0xFFFFFF, to & 0xFFFFFF, i / (double) span);
            int right = x + 5 + Math.min(span, i + 4);
            c.fill(x + 5 + i, y, right, y + 1, 0xFF000000 | rgb);
            if (!Ultra.enabled) {
                c.fill(x + 5 + i, y + 1, right, y + 2, 0x70000000 | rgb);
                c.fill(x + 5 + i, y - 1, right, y, 0x40000000 | rgb);
            }
        }
        int at = x + PAD;
        for (int i = 0; i < parts; i++) {
            if (i > 0) {
                c.fill(at + GAP / 2 - 1, y + 7, at + GAP / 2 + 1, y + 9, 0x90FFFFFF); // разделитель
                at += GAP;
            }
            Txt.draw(c, Fonts.of(c), PARTS[i], at, y + 4, i == 0 ? 0xFF000000 | from & 0xFFFFFF : 0xFFF0F0F8);
            at += WIDTHS[i];
        }
    }
}
