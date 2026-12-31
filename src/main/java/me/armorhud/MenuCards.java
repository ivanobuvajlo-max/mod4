package me.armorhud;

import java.util.List;
import net.minecraft.client.gui.DrawContext;

/** Карточки модулей: каскадное появление, подсветка, переключатели и ползунки. */
final class MenuCards {
    private MenuCards() {
    }

    private static final java.util.Map<MenuScreen.Module, String> KEYS = new java.util.IdentityHashMap<>();

    static void draw(MenuScreen m, DrawContext c, int mouseX, int mouseY) {
        List<MenuScreen.Module> list = m.visible();
        m.scroll = Math.max(0, Math.min(m.scroll, m.maxScroll()));
        long now = System.currentTimeMillis();
        int width = m.cardWidth();

        // Всё, что выходит за область списка, обрезается.
        c.enableScissor(m.listX(), m.listY() - 2, m.left() + m.windowWidth(), m.listY() + m.listHeight());
        for (int i = 0; i < list.size(); i++) {
            MenuScreen.Module mod = list.get(i);
            int x = m.cardX(i);
            int y = m.cardY(i);
            if (y + MenuScreen.CARD < m.listY() - 4 || y > m.listY() + m.listHeight() + 4) {
                continue;
            }
            boolean hover = MenuScreen.inside(mouseX, mouseY, x, y, width, MenuScreen.CARD)
                && MenuScreen.inside(mouseX, mouseY, m.listX(), m.listY(), m.windowWidth(), m.listHeight());
            String key = KEYS.computeIfAbsent(mod, x1 -> x1.tab() + "/" + x1.name());
            float glow = m.hovers.getOrDefault(key, 0f);
            glow += ((hover ? 1f : 0f) - glow) * m.frameK;
            m.hovers.put(key, glow);

            // Каскад: строки въезжают по очереди при открытии и смене раздела.
            float in = Math.max(0f, Math.min(1f, (now - m.tabAt - Math.min(i, 12) * 26L) / 240f));
            c.getMatrices().pushMatrix();
            c.getMatrices().translate((1 - in) * (1 - in) * 48, -glow * 1.5f);
            float pop = 0.9f + 0.1f * (in >= 1f ? 1f : 1f - (float) (Math.exp(-6 * in) * Math.cos(9 * in)));
            pop *= m.cardScale(key, hover && mod.slider() == null);
            c.getMatrices().translate(x + width / 2f, y + MenuScreen.CARD / 2f);
            c.getMatrices().scale(pop, pop);
            c.getMatrices().translate(-(x + width / 2f), -(y + MenuScreen.CARD / 2f));
            MenuStyle.card(c, x, y, width, MenuScreen.CARD, glow,
                mod.slider() == null && mod.value().get().equals("ON") ? 1f : 0f);
            if (mod.name().equals("Boost Stats")) { // информационная строка, не кнопка
                MenuPaint.label(c, Perf.stats(), width - 16, 0.85f).draw(c, x + 8, y + 8, Theme.soft());
                c.getMatrices().popMatrix();
                continue;
            }
            Icons.draw(c, mod.tab(), mod.name(), x + 5 - glow * 0.5f, y + 5 - glow * 0.5f, 0.7f + 0.08f * glow);

            if (mod.slider() != null) {
                // Значение стоит строкой ниже, поэтому названию доступна вся ширина.
                MenuPaint.label(c, mod.name(), width - 28, 0.8f).draw(c, x + 20, y + 4, 0xFFFFFFFF);
                MenuPaint.slider(c, mod, x, y, width, glow, m.knobs, m.frameK, m.dragged == mod);
                c.getMatrices().popMatrix();
                continue;
            }

            String value = mod.value().get();
            boolean toggle = value.equals("ON")
                || value.equals("OFF") && !m.options.containsKey(key);
            MenuPaint.Label shown = toggle ? null
                : MenuPaint.label(c, Lang.tr(value), Math.min(90, (width - 24) * 2 / 5), 0.7f);
            int right = toggle ? 24 : shown.width() + 6;
            MenuPaint.label(c, mod.name(), width - 24 - right, 0.85f).draw(c, x + 20, y + 8, 0xFFFFFFFF);

            if (toggle) {
                float goal = value.equals("ON") ? 1f : 0f;
                float knob = m.knobs.getOrDefault(key, goal);
                knob += (goal - knob) * m.frameK;
                m.knobs.put(key, knob);
                MenuPaint.switchKnob(c, x + width - 24, y + 6, knob);
            } else {
                shown.draw(c, x + width - right, y + 8, Theme.soft());
            }
            c.getMatrices().popMatrix();
        }
        c.disableScissor();

        MenuPaint.scrollbar(c, m);
    }
}
