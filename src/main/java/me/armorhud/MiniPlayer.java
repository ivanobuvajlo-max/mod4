package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Маленькое окошко «сейчас играет»: название, кнопки и перемотка. */
final class MiniPlayer {
    static final int W = 200, H = 40;
    static final int DEFAULT_X = 52, DEFAULT_Y = 24; // сверху по центру, ниже водяного знака
    static int x = DEFAULT_X, y = DEFAULT_Y; // положение на экране в процентах

    private MiniPlayer() {
    }

    private static String trimmedOf, trimmedText;
    private static Object trimmedFont;

    private static String trimmed(net.minecraft.client.font.TextRenderer font, String title) {
        if (title != trimmedOf || font != trimmedFont) {
            trimmedOf = title;
            trimmedFont = font;
            trimmedText = font.getWidth(title) <= W - 16 ? title
                : font.trimToWidth(title, W - 16 - font.getWidth("...")).stripTrailing() + "...";
        }
        return trimmedText;
    }

    static void draw(DrawContext c, int left, int top, int mouseX, int mouseY, boolean buttons) {
        var text = Fonts.get();
        boolean playing = Music.current != null;
        Ui.panel(c, left, top, W, H, 9, Theme.rgb(), 0.1f);
        String title = playing ? Music.name(Music.current) : "Nothing playing";
        Txt.draw(c, Fonts.of(c), trimmed(text, title), left + 8, top + 6, 0xFFFFFFFF);
        if (buttons) {
            String[] labels = {"<<", playing && !Music.paused() ? "||" : ">", ">>", "X"};
            for (int i = 0; i < labels.length; i++) {
                int bx = left + 8 + i * 27;
                boolean hover = MenuScreen.inside(mouseX, mouseY, bx, top + 17, 24, 13);
                Ui.round(c, bx, top + 17, 24, 13, 5, hover ? 0xC0000000 | Theme.rgb() : 0x50FFFFFF);
                Txt.centered(c, Fonts.of(c), labels[i], bx + 12, top + 20, 0xFFFFFFFF);
            }
        }
        if (playing) {
            String state = Music.paused() ? "Paused" : "Playing";
            Txt.draw(c, Fonts.of(c), state, left + W - 8 - Txt.width(text, state), top + 20, Theme.soft());
        }
        int bar = W - 16;
        Ui.round(c, left + 8, top + 33, bar, 3, 1, 0x60FFFFFF);
        if (playing) {
            Ui.round(c, left + 8, top + 33, Math.max(3, (int) (bar * Music.progress())), 3, 1, 0xFFFFFFFF);
        }
    }

    /** true, если щелчок пришёлся в окошко. */
    static boolean click(double mx, double my, int left, int top) {
        if (!MenuScreen.inside(mx, my, left, top, W, H)) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            if (MenuScreen.inside(mx, my, left + 8 + i * 27, top + 17, 24, 13)) {
                if (i == 0) {
                    Music.skip(-1);
                } else if (i == 1) {
                    if (Music.current == null) {
                        Music.skip(1);
                    } else {
                        Music.toggle();
                    }
                } else if (i == 2) {
                    Music.skip(1);
                } else {
                    Music.stop();
                }
                UiSounds.click();
                return true;
            }
        }
        if (my >= top + 31) {
            Music.seek((float) ((mx - left - 8) / (W - 16)));
        }
        return true;
    }

    /** Карточка во время игры, без кнопок. */
    static void hud(DrawContext c) {
        var client = MinecraftClient.getInstance();
        if (Music.current == null || !Music.hudEnabled || client.currentScreen instanceof MenuScreen
                || client.currentScreen instanceof MiniPlayerScreen) {
            return;
        }
        float scale = Music.hudScale / 100f;
        int left = (int) ((c.getScaledWindowWidth() - W * scale) * x / 100f);
        int top = (int) ((c.getScaledWindowHeight() - H * scale) * y / 100f);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(left, top);
        c.getMatrices().scale(scale, scale);
        draw(c, 0, 0, -1, -1, false);
        c.getMatrices().popMatrix();
    }
}
