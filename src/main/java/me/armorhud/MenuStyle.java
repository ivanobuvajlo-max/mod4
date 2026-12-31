package me.armorhud;

import me.armorhud.render.ProceduralTextures;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;

/** Четыре оформления окна меню. */
public final class MenuStyle {
    public static final String[] NAMES = {"Dark Glass", "Liquid Glass", "Matte Dark", "Frosted Ice"};
    public static int current = 0;

    private MenuStyle() {
    }

    // По порядку стилей: заливка окна, грань, заливка карточки.
    private static final int[] FILL = {0xD60D0F16, 0x8C141822, 0xF0101115, 0xB8161E2C};
    private static final int[] EDGE = {0x24FFFFFF, 0x80FFFFFF, 0x18FFFFFF, 0x709FD8FF};
    private static final int[] CARD = {0x14FFFFFF, 0x10FFFFFF, 0xFF1C1E25, 0x1CBFE4FF};

    static void window(DrawContext c, int x, int y, int w, int h, int mouseX, int mouseY) {
        if (Ultra.enabled) {
            Ui.round(c, x - 1, y - 1, w + 2, h + 2, 13, EDGE[current]);
            Ui.round(c, x, y, w, h, 12, FILL[current] | 0xFF000000);
            return;
        }
        Ui.shadow(c, x, y, w, h, 12);
        if (current == 0) {
            // Dark Glass: мягкий световой контур в цвет темы, два слоя затухают наружу.
            Ui.round(c, x - 3, y - 3, w + 6, h + 6, 15, 0x14000000 | Theme.rgb());
            Ui.round(c, x - 2, y - 2, w + 4, h + 4, 14, 0x22000000 | Theme.rgb());
            Ui.round(c, x - 1, y - 1, w + 2, h + 2, 13, 0x58000000 | Theme.rgb());
        } else {
            Ui.round(c, x - 1, y - 1, w + 2, h + 2, 13, EDGE[current]);
        }
        Ui.round(c, x, y, w, h, 12, FILL[current]);
        if (current == 0) {
            // Мягкий акцентный отсвет сверху.
            glow(c, x + w / 2 - w / 3, y - 30, w * 2 / 3, 70, 0x30000000 | Theme.rgb());
        } else if (current == 1) {
            Ui.glass(c, x, y, w, h, 12, Theme.rgb(), 0.3f);
            c.fill(x + 14, y + 1, x + w - 14, y + 2, Ui.faded(0xB0FFFFFF)); // блик по верхней кромке
            // Отблеск за курсором, не выходит за окно.
            c.enableScissor(x + 2, y + 2, x + w - 2, y + h - 2);
            glow(c, mouseX - 60, mouseY - 60, 120, 120, 0x34FFFFFF);
            c.disableScissor();
        } else if (current == 3) {
            c.fillGradient(x + 2, y + 2, x + w - 2, y + h / 3, Ui.faded(0x2CBFE4FF), 0x00BFE4FF);
        }
    }

    /** Плашка HUD в стиле выбранного меню: тёмное или жидкое стекло. */
    static void hud(DrawContext c, int x, int y, int w, int h, int radius) {
        if (!Ultra.enabled && (current == 1 || current == 3)) {
            Ui.panel(c, x, y, w, h, radius, Theme.rgb(), 0.15f);
            return;
        }
        if (!Ultra.enabled) {
            Ui.shadow(c, x, y, w, h, radius); // тёмные стили не идут через Ui.panel
        }
        if (current == 0 && !Ultra.enabled) {
            Ui.round(c, x - 2, y - 2, w + 4, h + 4, radius + 2, 0x18000000 | Theme.rgb());
            Ui.round(c, x - 1, y - 1, w + 2, h + 2, radius + 1, 0x40000000 | Theme.rgb());
        } else {
            Ui.round(c, x - 1, y - 1, w + 2, h + 2, radius + 1, EDGE[current]);
        }
        Ui.round(c, x, y, w, h, radius, Ultra.enabled ? FILL[current] | 0xFF000000 : 0xA0000000 | FILL[current] & 0xFFFFFF);
    }

    /** Карточка; hover 0..1, active 0..1 — включённость модуля. */
    static void card(DrawContext c, int x, int y, int w, int h, float hover, float active) {
        if (Ultra.enabled) {
            int back = Ultra.solid(0xFFFFFF, 0.1f + 0.25f * hover);
            Ui.round(c, x, y, w, h, 9, active > 0.02f ? Solid.mix(back, Theme.rgb(), 0.3f * active) | 0xFF000000 : back);
            return;
        }
        Ui.round(c, x, y, w, h, 9, CARD[current]);
        if (active > 0.02f) {
            Ui.round(c, x, y, w, h, 9, (int) (46 * active) << 24 | Theme.rgb());
        }
        if (current == 1 || current == 3) {
            Ui.glass(c, x, y, w, h, 9, hover > 0.02f ? Theme.rgb() : 0xFFFFFF, hover);
        } else if (hover > 0.02f) {
            Ui.round(c, x, y, w, h, 9, (int) (30 * hover) << 24 | 0xFFFFFF);
        }
    }

    private static void glow(DrawContext c, int x, int y, int w, int h, int argb) {
        c.drawTexture(RenderPipelines.GUI_TEXTURED, ProceduralTextures.softGlow(), x, y, 0f, 0f,
            w, h, 128, 128, 128, 128, Ui.faded(argb));
    }
}
