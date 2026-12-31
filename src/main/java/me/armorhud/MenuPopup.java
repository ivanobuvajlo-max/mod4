package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Стеклянное окошко выбора значения: пружинит при открытии и быстро тает при закрытии. */
final class MenuPopup {
    private final MenuScreen menu;
    private MenuScreen.Module popup;
    private long popupAt;
    private long popupClosing;

    MenuPopup(MenuScreen menu) {
        this.menu = menu;
    }

    boolean isOpen() {
        return popup != null;
    }

    void open(MenuScreen.Module module) {
        popup = module;
        popupAt = System.currentTimeMillis();
        popupClosing = 0;
    }

    void close() {
        if (popupClosing == 0) {
            popupClosing = System.currentTimeMillis();
        }
    }

    private String[] names() {
        return menu.options.get(popup.tab() + "/" + popup.name());
    }

    /** Столько колонок, чтобы список поместился по высоте (звуков — 35). */
    private int columns() {
        int rows = Math.max(1, (screenHeight() - 40) / 17);
        return Math.max(names().length > 8 ? 2 : 1, (names().length + rows - 1) / rows);
    }

    private int columnWidth() {
        return Math.min(112, (screenWidth() - 20) / columns());
    }

    private int popupWidth() {
        return columns() * columnWidth() + 12;
    }

    private int popupHeight() {
        return (names().length + columns() - 1) / columns() * 17 + 28;
    }

    private int optionX(int i) {
        return (screenWidth() - popupWidth()) / 2 + 8 + i % columns() * columnWidth();
    }

    private int optionY(int i) {
        return (screenHeight() - popupHeight()) / 2 + 22 + i / columns() * 17;
    }

    private static int screenWidth() {
        return MinecraftClient.getInstance().getWindow().getScaledWidth();
    }

    private static int screenHeight() {
        return MinecraftClient.getInstance().getWindow().getScaledHeight();
    }

    void draw(DrawContext c, int mouseX, int mouseY) {
        if (popup == null) {
            return;
        }
        long now = System.currentTimeMillis();
        float in = Math.min(1f, (now - popupAt) / 260f);
        float out = popupClosing == 0 ? 0f : Math.min(1f, (now - popupClosing) / 110f);
        if (out >= 1f) {
            popup = null;
            return;
        }
        float spring = in >= 1f ? 1f : 1f - (float) (Math.exp(-7 * in) * Math.cos(8 * in));
        float scale = (0.85f + 0.15f * spring) * (1f - 0.12f * out);
        int sw = screenWidth(), sh = screenHeight();
        c.fill(0, 0, sw, sh, (int) (120 * in * (1f - out)) << 24);
        int w = popupWidth(), h = popupHeight(), x = (sw - w) / 2, y = (sh - h) / 2;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(sw / 2f, sh / 2f + (1f - in) * 8f + out * 10f);
        c.getMatrices().scale(scale, scale);
        c.getMatrices().translate(-sw / 2f, -sh / 2f);
        Ui.shadow(c, x, y, w, h, 12);
        Ui.round(c, x, y, w, h, 12, 0xD0202634);
        Ui.glass(c, x, y, w, h, 12, Theme.rgb(), 0.3f);
        MenuPaint.Label title = MenuPaint.label(c, popup.name(), w - 12, 1f);
        title.draw(c, x + (w - title.width()) / 2f, y + 8, 0xFFFFFFFF);
        String[] names = names();
        int cell = columnWidth() - 4;
        String selected = popup.value().get();
        for (int i = 0; i < names.length; i++) {
            int ox = optionX(i), oy = optionY(i);
            boolean hover = popupClosing == 0 && MenuScreen.inside(mouseX, mouseY, ox, oy, cell, 15);
            boolean on = names[i].equals(selected);
            if (hover || on) {
                Ui.glass(c, ox, oy, cell, 15, 7, on ? Theme.rgb() : 0xFFFFFF, on ? 0.9f : 0.2f);
            }
            MenuPaint.label(c, Lang.tr(names[i]), cell - 10, 0.8f)
                .draw(c, ox + 6, oy + 4, on ? 0xFFFFFFFF : 0xFFC8C4D4);
        }
        c.getMatrices().popMatrix();
    }

    void click(double mx, double my) {
        if (popupClosing != 0) {
            return;
        }
        String[] names = names();
        for (int i = 0; i < names.length; i++) {
            if (MenuScreen.inside(mx, my, optionX(i), optionY(i), columnWidth() - 4, 15)) {
                int current = java.util.Arrays.asList(names).indexOf(popup.value().get());
                popup.click().accept(i - Math.max(0, current));
                Config.save();
                close();
                return;
            }
        }
        if (!MenuScreen.inside(mx, my, (screenWidth() - popupWidth()) / 2, (screenHeight() - popupHeight()) / 2,
                popupWidth(), popupHeight())) {
            close();
        }
    }
}
