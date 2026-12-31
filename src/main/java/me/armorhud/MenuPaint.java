package me.armorhud;

import java.util.Map;
import net.minecraft.client.gui.DrawContext;

/** Мелкая отрисовка меню: текст, переключатель, ползунок и предпросмотр прицела. */
final class MenuPaint {
    private MenuPaint() {
    }

    /** Подобранная надпись: что рисовать, в каком масштабе и сколько она займёт. */
    record Label(String text, float scale, int width) {
        void draw(DrawContext c, float x, float y, int color) {
            c.getMatrices().pushMatrix();
            c.getMatrices().translate(x, y);
            c.getMatrices().scale(scale, scale);
            Txt.draw(c, Fonts.of(c), text, 0, 0, color);
            c.getMatrices().popMatrix();
        }
    }

    private static int textWidth(DrawContext c, String text, float scale) {
        c.getMatrices().pushMatrix();
        c.getMatrices().scale(scale, scale);
        int width = Fonts.of(c).getWidth(text);
        c.getMatrices().popMatrix();
        return width;
    }

    /** Вписывает строку в maxWidth: сначала уменьшает (не меньше 80% от scale), потом ставит «…». */
    static Label label(DrawContext c, String source, int maxWidth, float scale) {
        float s = Fonts.snap(c, scale);
        var font = Fonts.of(c);
        Fitted old = LABELS.get(source);
        if (old != null && old.font == font && old.maxWidth == maxWidth && old.scale == scale
                && old.snapped == s && old.russian == Lang.russian) {
            return old.label;
        }
        Label label = fit(c, source, maxWidth, scale, s);
        if (LABELS.size() > 1500) {
            LABELS.clear(); // защита от роста при долгой игре
        }
        LABELS.put(source, new Fitted(font, maxWidth, scale, s, Lang.russian, label));
        return label;
    }

    private record Fitted(Object font, int maxWidth, float scale, float snapped, boolean russian, Label label) {}

    private static final Map<String, Fitted> LABELS = new java.util.HashMap<>();

    private static Label fit(DrawContext c, String source, int maxWidth, float scale, float s) {
        String text = Lang.tr(source);
        float raw = textWidth(c, text, s);
        if (raw * s > maxWidth) {
            s = Fonts.snap(c, Math.max(scale * 0.8f, maxWidth / Math.max(1f, raw)));
            raw = textWidth(c, text, s);
        }
        String shown = text;
        if (raw * s > maxWidth) {
            int end = text.length();
            do {
                end--;
                shown = text.substring(0, Math.max(0, end)).stripTrailing() + "\u2026";
                raw = textWidth(c, shown, s);
            } while (end > 0 && raw * s > maxWidth);
        }
        return new Label(shown, s, (int) Math.ceil(raw * s));
    }

    static void small(DrawContext c, String text, int x, int y, float scale, int color) {
        float s = Fonts.snap(c, scale);
        new Label(Lang.tr(text), s, 0).draw(c, x, y, color);
    }

    static void scrollbar(DrawContext c, MenuScreen m) {
        int max = m.maxScroll();
        if (max > 0) {
            int bar = Math.max(16, m.listHeight() * m.listHeight() / (m.listHeight() + max));
            float shown = Math.max(0f, Math.min(1f, m.scrollShown / max));
            int y = m.listY() + Math.round((m.listHeight() - bar) * shown);
            c.fill(m.left() + m.windowWidth() - 5, y, m.left() + m.windowWidth() - 3, y + bar, Ui.faded(Theme.accent()));
        }
    }

    static void switchKnob(DrawContext c, int x, int y, float knob) {
        Ui.glass(c, x - 1, y - 1, 21, 12, 6, 0xFFFFFF, 0.1f);
        Ui.round(c, x - 1, y - 1, 21, 12, 6, (int) (knob * 180) << 24 | Theme.rgb());
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(knob * 9, 0f);
        Ui.round(c, x, y, 10, 10, 5, 0xF0FFFFFF);
        c.getMatrices().popMatrix();
    }

    static final int BAR_X = 22;
    /** Колонка значения справа и зазор между ней и бегунком. */
    static final int VALUE_W = 48, VALUE_GAP = 14; // ручка при нажатии выступает на 8px

    /** Длина дорожки: заканчивается строго перед колонкой значения. */
    static int barWidth(int cardWidth) {
        return cardWidth - BAR_X - VALUE_W - 4 - VALUE_GAP;
    }

    static String sliderText(MenuScreen.Slider s, int value) {
        return s.suffix().equals("x") ? "x" + value : value + s.suffix();
    }

    static void slider(DrawContext c, MenuScreen.Module m, int x, int y, int width, float glow,
            Map<String, Float> knobs, float frameK, boolean dragged) {
        MenuScreen.Slider s = m.slider();
        int value = s.get().getAsInt();
        String text = sliderText(s, value);
        Label label = label(c, text, VALUE_W, 0.7f);
        label.draw(c, x + width - 4 - label.width(), y + 13, Theme.soft()); // на уровне дорожки

        int barWidth = barWidth(width);
        y -= 7; // компактная карточка: полоса выше
        float goal = Math.max(0, Math.min(value - s.min(), s.max() - s.min())) / (float) (s.max() - s.min());
        String key = m.tab() + "/" + m.name();
        float shown = knobs.getOrDefault(key, goal);
        // Бегунок догоняет значение: даже крупный шаг выглядит плавно.
        shown += (goal - shown) * (dragged ? Math.min(1f, frameK * 1.8f) : frameK);
        knobs.put(key, shown);
        float grow = dragged ? 1f : glow;

        Ui.round(c, x + BAR_X, y + 21, barWidth, 4, 2, 0x50000000);
        c.fill(x + BAR_X + 1, y + 24, x + BAR_X - 1 + barWidth, y + 25, Ui.faded(0x30FFFFFF));
        int filled = Math.round(barWidth * shown);
        if (filled > 3) {
            Ui.round(c, x + BAR_X, y + 21, filled, 4, 2, Theme.accent());
            c.fill(x + BAR_X + 2, y + 21, x + BAR_X - 2 + filled, y + 22, Ui.faded(0x70FFFFFF));
        }
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x + BAR_X + barWidth * shown, y + 23);
        c.getMatrices().scale(1f + 0.3f * grow, 1f + 0.3f * grow);
        Ui.round(c, -6, -4, 12, 8, 4, (int) (245 - 90 * grow) << 24 | 0xFFFFFF);
        if (!Ultra.enabled) { // в Ultra плашка закрыла бы сам бегунок
            Ui.glass(c, -6, -4, 12, 8, 4, 0xFFFFFF, grow);
        }
        c.getMatrices().popMatrix();
    }

    /** Предпросмотр прицела слева от окна; если слева нет места — в правом углу шапки. */
    static void preview(DrawContext c, int left, int top, int windowWidth, int windowHeight,
            int width, int height) {
        boolean outside = left >= 52;
        int boxW = outside ? 42 : 44;
        int boxH = outside ? 40 : 22;
        int x = outside ? left - 48 : left + windowWidth - boxW - 6;
        int y = outside ? top + windowHeight - 45 : top + 5;
        Ui.round(c, x, y, boxW, boxH, 6, 0xFF101014);
        c.enableScissor(x, y, x + boxW, y + boxH);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x + boxW / 2 - width / 2, y + boxH / 2 - height / 2);
        Crosshair.draw(c);
        c.getMatrices().popMatrix();
        c.disableScissor();
    }

    static void clearCache() {
        LABELS.clear();
    }
}
