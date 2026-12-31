package me.armorhud;

import me.armorhud.render.AnimationEngine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Меню на правый Shift: разделы слева, поиск сверху, карточки с прокруткой.
 * Окно шире прежнего на 120 px, высота не изменилась. Открытие: проявление из прозрачности,
 * масштаб пружиной 0.94 -> 1.0 и поочерёдный въезд строк; закрытие в обратную сторону.
 */
public class MenuScreen extends Screen {
    record Slider(int min, int max, int step, IntSupplier get, IntConsumer set, String suffix) {}
    record Module(String tab, String name, String info, Supplier<String> value, IntConsumer click,
            Slider slider) {}

    static final String[] TABS = {"Combat", "Visuals", "Particles", "HUD", "Music", "Settings"};
    static final int SIDEBAR = 96;
    private static final int CLOSE_MS = 160;
    static final int CARD = 22;
    static final int ROW = CARD + 4;
    private static String tab = TABS[0];
    public static boolean blur = true;
    /** Ждём клавишу для бинда оптимизации спавна. */
    boolean bindingKey;

    private final List<Module> modules = new ArrayList<>();
    final Map<String, String[]> options = new HashMap<>();
    final MenuPopup chooser = new MenuPopup(this);
    final Map<String, Float> hovers = new HashMap<>();
    final Map<String, Float> knobs = new HashMap<>();
    private TextFieldWidget search;
    int scroll;
    float scrollShown;
    Module dragged;
    long tabAt;
    float frameK;
    private long openedAt = System.currentTimeMillis();
    private long closingAt;
    private String tipText = "";
    private int tipX, tipY;
    private float tipAlpha;
    private final AnimationEngine.SpringValue opening = new AnimationEngine.SpringValue(0.94f, 1f, 260f, 22f);
    /** Пружины карточек: создаются один раз на карточку. */
    private final Map<String, AnimationEngine.SpringValue> springs = new HashMap<>();
    private float tabY = -1;
    private final List<MenuGroups.Group> groups;
    private MenuGroups.Group group; // открытое окно настроек, null — главное окно
    private int mainScroll;

    public MenuScreen() {
        super(Text.literal("Lumen"));
        tabAt = openedAt;
        MenuModules.combat(this);
        MenuModules.visuals(this);
        MenuModules.particles(this);
        MenuSystem.hud(this);
        MenuSystem.music(this);
        MenuSystem.settings(this);
        groups = MenuGroups.build(modules);
        UiSounds.open();
    }

    void add(String tab, String name, String info, Supplier<String> value, IntConsumer click) {
        modules.add(new Module(tab, name, info, value, click, null));
    }

    void slider(String tab, String name, int min, int max, int step, IntSupplier get, IntConsumer set,
            String suffix) {
        modules.add(new Module(tab, name, "", null, null, new Slider(min, max, step, get, set, suffix)));
    }

    void choice(String tab, String name, String[] names) {
        options.put(tab + "/" + name, names);
    }

    static String onOff(boolean on) {
        return on ? "ON" : "OFF";
    }

    private AnimationEngine.SpringValue spring(String key) {
        return springs.computeIfAbsent(key, k -> new AnimationEngine.SpringValue(1f, 1f, 420f, 22f));
    }

    /** Масштаб карточки в этом кадре: чуть растёт под мышью и пружинит после щелчка. */
    float cardScale(String key, boolean hover) {
        AnimationEngine.SpringValue spring = spring(key);
        spring.target = hover ? 1.012f : 1f;
        return spring.update(AnimationEngine.delta());
    }

    /** Щелчок: карточка вжимается и отпружинивает. */
    void press(String key) {
        AnimationEngine.SpringValue spring = spring(key);
        spring.value = 0.95f;
        spring.velocity = 0f;
    }

    // Размеры окна подстраиваются под маленький экран.
    private int mainWidth() {
        return Math.min(480, width - 12);
    }

    /** Место под мини-плеер, когда играет музыка. */
    private int reserve() {
        return Music.current != null ? MiniPlayer.H + 4 : 0;
    }

    /** Две колонки только пока карточка не уже 130 px, иначе названия не помещаются. */
    int columns() {
        return group == null && (mainWidth() - SIDEBAR - 18) / 2 >= 130 ? 2 : 1;
    }

    int windowWidth() {
        return group != null ? Math.min(320, width - 12) : mainWidth();
    }

    int windowHeight() {
        return Math.min(236, height - 12 - reserve());
    }

    int left() {
        return (width - windowWidth()) / 2;
    }

    int top() {
        return (height - windowHeight() - reserve()) / 2;
    }

    int listX() {
        return left() + (group != null ? 8 : SIDEBAR + 8);
    }

    int listY() {
        return top() + 30;
    }

    int listHeight() {
        return windowHeight() - 36;
    }

    int cardWidth() {
        if (group != null) {
            return windowWidth() - 20;
        }
        return columns() == 2 ? (windowWidth() - SIDEBAR - 18) / 2 : windowWidth() - SIDEBAR - 14;
    }

    int cardX(int index) {
        return listX() + (index % columns()) * (cardWidth() + 4);
    }

    int cardY(int index) {
        return listY() + (index / columns()) * ROW - Math.round(scrollShown);
    }

    private boolean gridMode() {
        return group == null && search.getText().isEmpty();
    }

    int maxScroll() {
        int count = gridMode() ? tabGroups().size() : visible().size();
        int content = (count + columns() - 1) / columns() * (gridMode() ? MenuGroups.ROW : ROW);
        return Math.max(0, content - 4 - listHeight());
    }

    private List<MenuGroups.Group> tabList;
    private String tabListFor, foundFor;
    private int tabListSize;
    private boolean foundRussian;
    private List<Module> found;

    List<MenuGroups.Group> tabGroups() {
        if (tabList == null || !tab.equals(tabListFor) || tabListSize != groups.size()) {
            tabList = groups.stream().filter(g -> g.tab().equals(tab)).toList();
            tabListFor = tab;
            tabListSize = groups.size();
        }
        return tabList;
    }

    /** Строки настроек на экране: открытый пункт или результаты поиска. */
    List<Module> visible() {
        if (group != null) {
            return group.modules();
        }
        String typed = search.getText();
        if (typed.isEmpty()) {
            return List.of();
        }
        if (typed.equals(foundFor) && foundRussian == Lang.russian) {
            return found;
        }
        String query = typed.toLowerCase();
        foundFor = typed;
        foundRussian = Lang.russian;
        found = modules.stream().filter(m -> m.name().toLowerCase().contains(query)
                || Lang.tr(m.name()).toLowerCase().contains(query)).toList();
        return found;
    }

    void openGroup(MenuGroups.Group next) {
        mainScroll = scroll;
        group = next;
        setFocused(null);
        resetScroll(0);
    }

    private void closeGroup() {
        group = null;
        dragged = null;
        resetScroll(mainScroll);
    }

    private void resetScroll(int value) {
        scroll = value;
        scrollShown = value;
        tabAt = System.currentTimeMillis();
    }

    static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    protected void init() {
        String old = search == null ? "" : search.getText();
        search = new TextFieldWidget(Fonts.get(), 0, 0, mainWidth() - SIDEBAR - 26, 12, Text.literal("Search"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Search settings..."));
        search.setText(old);
        search.setChangedListener(text -> {
            scroll = 0;
            scrollShown = 0;
            tabAt = System.currentTimeMillis();
        });
        addDrawableChild(search);
    }

    /** Поле поиска держит свой TextRenderer, поэтому после смены шрифта создаётся заново. */
    void refreshFont() {
        clearAndInit();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        Ui.ensureBlur();
        if (client.world == null) {
            context.fillGradient(0, 0, width, height, 0xFF9DB2C9, 0xFF53667E);
            if (!Ultra.enabled) {
                applyBlur(context);
            }
            return;
        }
        if (blur && !Ultra.enabled) {
            applyBlur(context); // штатное размытие игры, сила — в настройках доступности
        }
        float t = Math.min(1f, (System.currentTimeMillis() - openedAt) / 420f);
        if (closingAt != 0) {
            t *= 1f - Math.min(1f, (System.currentTimeMillis() - closingAt) / (float) CLOSE_MS);
        }
        context.fill(0, 0, width, height, (int) (0x26 * t) << 24 | 0x000010);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        int x = left();
        int y = top();
        frameK = AnimationEngine.smooth(0f, 1f, 16f, AnimationEngine.delta());
        scrollShown += (scroll - scrollShown) * frameK;
        // Отпускание кнопки могло не дойти (alt-tab, потеря фокуса) — ползунок не должен «залипнуть».
        if (dragged != null && GLFW.glfwGetMouseButton(GLFW.glfwGetCurrentContext(),
                GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) {
            dragged = null;
            Config.save();
        }

        // Рамки HUD под окном: блоки можно тянуть прямо при открытом меню.
        if (closingAt == 0 && !chooser.isOpen()) {
            HudDrag.draw(c, client, width, height, mouseX, mouseY);
        }

        float dt = AnimationEngine.delta();
        // Открытие: подъём, проявление и пружинный масштаб; закрытие — обратно.
        long now = System.currentTimeMillis();
        float t = Math.min(1f, (now - openedAt) / 450f);
        float ease = t >= 1f ? 1f : 1f - (float) Math.pow(2, -10 * t);
        float out = closingAt == 0 ? 0 : Math.min(1f, (now - closingAt) / (float) CLOSE_MS);
        float scale = opening.update(dt);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(width / 2f, height / 2f + (1 - ease) * 12 + out * out * 24);
        c.getMatrices().scale(scale, scale);
        c.getMatrices().translate(-width / 2f, -height / 2f);
        Ui.fade = AnimationEngine.easeOutCubic((now - openedAt) / 220f) * (1f - out * out);
        search.visible = group == null && Ui.fade > 0.5f; // поле игры рисует себя без прозрачности
        search.setX((width - mainWidth()) / 2 + SIDEBAR + 14);
        search.setY(y + 11);
        boolean blocked = chooser.isOpen();
        int mx = blocked ? -1 : mouseX;
        int my = blocked ? -1 : mouseY;
        MenuStyle.window(c, x, y, windowWidth(), windowHeight(), mx, my);

        // Переливающаяся полоска по верхнему краю окна.
        int span = windowWidth() - 24;
        for (int i = 0; i < span; i += 8) {
            float light = (float) (0.5 + 0.5 * Math.sin(i / 28.0 - now / 450.0));
            c.fill(x + 12 + i, y + 1, x + 12 + Math.min(i + 8, span), y + 3,
                Ui.faded((int) (60 + 195 * light) << 24 | Theme.rgb()));
        }
        if (group == null) {
            Ui.glass(c, x + 4, y + 4, SIDEBAR - 4, windowHeight() - 8, 9, Theme.rgb(), 0f);
            Ui.glass(c, x + SIDEBAR + 8, y + 6, windowWidth() - SIDEBAR - 14, 19, 8, 0xFFFFFF, 0f);
            // Название целиком в боковой панели: при широком шрифте чуть сжимается.
            float fit = Math.min(1f, (SIDEBAR - 26) / (float) Math.max(1, Txt.width(Fonts.get(), "Lumen V60 Pro Optimized")));
            c.getMatrices().pushMatrix();
            c.getMatrices().translate(x + 10, y + 9);
            c.getMatrices().scale(fit, fit);
            Txt.draw(c, Fonts.of(c), "Lumen V60 Pro Optimized", 0, 0, 0xFFFFFFFF);
            c.getMatrices().popMatrix();
            MenuPaint.small(c, "Release", x + 10, y + 19, 0.7f, Theme.soft());
            drawTabs(c, mx, my);
            if (hudButtons()) {
                hudButton(c, 0, Lang.russian ? "Редактор HUD" : "Edit HUD", mx, my);
                hudButton(c, 1, Lang.russian ? "Сбросить HUD" : "Reset HUD", mx, my);
            }
        } else {
            Ui.glass(c, x + 8, y + 7, 46, 17, 8, 0xFFFFFF, inside(mx, my, x + 8, y + 7, 46, 17) ? 0.6f : 0f);
            Txt.draw(c, Fonts.of(c), Lang.russian ? "< Назад" : "< Back", x + 14, y + 12, 0xFFFFFFFF);
            MenuPaint.Label title = MenuPaint.label(c, group.title(), windowWidth() - 120, 1f);
            title.draw(c, x + (windowWidth() - title.width()) / 2f, y + 12, 0xFFFFFFFF);
        }
        if (gridMode()) {
            MenuGroups.draw(this, c, mx, my);
        } else {
            MenuCards.draw(this, c, mx, my);
        }
        if (group != null && group.title().equals("Crosshair")) {
            MenuPaint.preview(c, left(), top(), windowWidth(), windowHeight(), width, height);
        }
        if (!gridMode() && visible().isEmpty()) {
            MenuPaint.small(c, Lang.russian ? "Ничего не найдено" : "Nothing found", listX() + 4, listY() + 6, 0.85f, Theme.soft());
        }
        super.render(c, mouseX, mouseY, delta);
        c.getMatrices().popMatrix();
        Ui.fade = 1f; // плеер, подсказки и уведомления рисуются как обычно
        if (Music.current != null) {
            MiniPlayer.draw(c, (width - MiniPlayer.W) / 2, y + windowHeight() + 4, mx, my, true);
        }
        drawTip(c, mouseX, mouseY, !blocked && closingAt == 0 && dragged == null);
        chooser.draw(c, mouseX, mouseY);
        Notifications.draw(c, client);
    }

    /** Подсказка: что делает пункт под мышью. */
    private void drawTip(DrawContext c, int mouseX, int mouseY, boolean allowed) {
        String found = allowed && inside(mouseX, mouseY, listX(), listY(),
            windowWidth() - (group != null ? 16 : SIDEBAR + 8), listHeight()) ? tipAt(mouseX, mouseY) : "";
        if (!found.isEmpty()) {
            tipText = found;
            tipX = mouseX;
            tipY = mouseY;
        }
        tipAlpha = AnimationEngine.smooth(tipAlpha, found.isEmpty() ? 0f : 1f, 14f, AnimationEngine.delta());
        if (tipAlpha > 0.04f && !tipText.isEmpty()) {
            paintTip(c, tipText, tipX, tipY, tipAlpha);
        }
    }

    private String tipAt(int mouseX, int mouseY) {
        String text = "";
        String place = "";
        if (gridMode()) {
            List<MenuGroups.Group> list = tabGroups();
            for (int i = 0; i < list.size(); i++) {
                int y = listY() + (i / columns()) * MenuGroups.ROW - Math.round(scrollShown);
                if (inside(mouseX, mouseY, cardX(i), y, cardWidth(), MenuGroups.HEIGHT)) {
                    text = Lang.tip(list.get(i).title(), "");
                    place = Lang.tip("@" + list.get(i).title(), "");
                    if (MenuGroups.toggle(list.get(i)) != null) {
                        text += Lang.russian ? " ЛКМ — вкл/выкл, ПКМ — настройки." : " LMB toggles, RMB opens settings.";
                    }
                }
            }
        } else {
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                if (inside(mouseX, mouseY, cardX(i), cardY(i), cardWidth(), CARD)) {
                    Module hovered = list.get(i);
                    text = Lang.tip(hovered.name(), hovered.info());
                    for (MenuGroups.Group g : groups) {
                        if (g.modules().contains(hovered)) {
                            place = Lang.tip("@" + g.title(), "");
                        }
                    }
                }
            }
        }
        if (!text.isEmpty() && !place.isEmpty()) {
            text += (Lang.russian ? " Где видно: " : " Where: ") + place + ".";
        }
        return text;
    }

    private String wrapOf;
    private Object wrapFont;
    private int wrapMax;
    private final List<String> wrapped = new ArrayList<>();

    private void wrap(net.minecraft.client.font.TextRenderer font, String text, int max) {
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (font.getWidth(next) > max && !line.isEmpty()) {
                wrapped.add(line);
                line = word;
            } else {
                line = next;
            }
        }
        wrapped.add(line);
    }

    private void paintTip(DrawContext c, String text, int mouseX, int mouseY, float alpha) {
        var font = Fonts.of(c);
        int max = Math.min(200, width - 24);
        if (!text.equals(wrapOf) || font != wrapFont || max != wrapMax) {
            wrapOf = text;
            wrapFont = font;
            wrapMax = max;
            wrapped.clear();
            wrap(font, text, max);
        }
        int w = 0;
        for (String s : wrapped) {
            w = Math.max(w, Txt.width(font, s));
        }
        w += 12;
        List<String> lines = wrapped;
        int h = lines.size() * 11 + 9;
        int x = Math.max(4, Math.min(mouseX + 10, width - w - 4));
        int y = mouseY + 20 + h > height - 4 ? Math.max(4, mouseY - h - 16) : mouseY + 20;
        c.createNewRootLayer();
        y += Math.round((1f - alpha) * 4); // всплывает снизу
        // Тень отделяет подсказку от строк под ней.
        for (int i = 4; i >= 1; i--) {
            Ui.round(c, x - i * 2, y - i * 2 + 2, w + i * 4, h + i * 4, 7 + i * 2, (int) (34 * alpha) << 24);
        }
        Ui.round(c, x - 1, y - 1, w + 2, h + 2, 8, (int) (170 * alpha) << 24 | Theme.rgb());
        Ui.round(c, x, y, w, h, 7, (int) (252 * alpha) << 24 | 0x10121A);
        int ink = (int) (255 * alpha) << 24 | 0xFFFFFF;
        for (int i = 0; i < lines.size(); i++) {
            c.drawTextWithShadow(font, lines.get(i), x + 6, y + 6 + i * 11, ink);
        }
    }

    private void drawTabs(DrawContext c, int mouseX, int mouseY) {
        // Подсветка раздела плавно переезжает на выбранный.
        if (search.getText().isEmpty()) {
            int index = 0;
            while (index < TABS.length - 1 && !TABS[index].equals(tab)) {
                index++;
            }
            float goal = index * 18;
            tabY = tabY < 0 ? goal : tabY + (goal - tabY) * frameK;
            c.getMatrices().pushMatrix();
            c.getMatrices().translate(0f, tabY); // дробный сдвиг: переезд без ступенек
            Ui.glass(c, left() + 8, top() + 28, SIDEBAR - 12, 17, 8, Theme.rgb(), 0.9f);
            c.getMatrices().popMatrix();
        }
        for (int i = 0; i < TABS.length; i++) {
            int x = left() + 8;
            int y = top() + 28 + i * 18;
            boolean selected = TABS[i].equals(tab) && search.getText().isEmpty();
            if (!selected && inside(mouseX, mouseY, x, y, SIDEBAR - 12, 17)) {
                Ui.glass(c, x, y, SIDEBAR - 12, 17, 9, 0xFFFFFF, 0.1f);
            }
            Icons.draw(c, TABS[i], "", x + 5, y + 2, 0.75f);
            Txt.draw(c, Fonts.of(c), Lang.tr(TABS[i]), x + 20, y + 5, selected ? 0xFFFFFFFF : 0xFFE8E6F0);
        }
    }

    /** Две кнопки внизу боковой панели; на очень низком окне они есть только во вкладке HUD. */
    private boolean hudButtons() {
        return group == null && windowHeight() >= 186;
    }

    private int hudButtonY(int index) {
        return top() + windowHeight() - 44 + index * 19;
    }

    private void hudButton(DrawContext c, int index, String label, int mouseX, int mouseY) {
        int x = left() + 8, y = hudButtonY(index);
        Ui.glass(c, x, y, SIDEBAR - 12, 17, 8, 0xFFFFFF, inside(mouseX, mouseY, x, y, SIDEBAR - 12, 17) ? 0.7f : 0.1f);
        Txt.centered(c, Fonts.of(c), label, x + (SIDEBAR - 12) / 2, y + 5, 0xFFFFFFFF);
    }

    /** Ставит ползунок по положению мыши, с округлением до шага. */
    private void moveSlider(Module module, double mouseX) {
        Slider s = module.slider();
        int index = visible().indexOf(module);
        if (index < 0) {
            return;
        }
        double part = Math.max(0, Math.min(1, (mouseX - cardX(index) - MenuPaint.BAR_X) / MenuPaint.barWidth(cardWidth())));
        int steps = (int) Math.round(part * (s.max() - s.min()) / s.step());
        s.set().accept(s.min() + steps * s.step());
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closingAt != 0) {
            return true;
        }
        double mx = click.x();
        double my = click.y();
        bindingKey = false; // щелчок мимо отменяет ожидание клавиши
        if (chooser.isOpen()) {
            chooser.click(mx, my);
            return true;
        }
        if (Music.current != null && MiniPlayer.click(mx, my, (width - MiniPlayer.W) / 2,
                top() + windowHeight() + 4)) {
            return true;
        }
        if (click.button() == 0 && !inside(mx, my, left(), top(), windowWidth(), windowHeight())
                && HudDrag.press(client, mx, my, width)) {
            return true;
        }
        if (hudButtons()) {
            for (int i = 0; i < 2; i++) {
                if (inside(mx, my, left() + 8, hudButtonY(i), SIDEBAR - 12, 17)) {
                    UiSounds.click();
                    if (i == 1) {
                        HudDrag.reset();
                    } else if (client.player != null) {
                        Config.save();
                        client.setScreen(new HudEditorScreen());
                    }
                    return true;
                }
            }
        }
        if (group != null) {
            if (inside(mx, my, left() + 8, top() + 7, 46, 17)
                    || !inside(mx, my, left(), top(), windowWidth(), windowHeight())) {
                closeGroup();
                UiSounds.click();
                return true;
            }
        } else {
            for (int i = 0; i < TABS.length; i++) {
                if (inside(mx, my, left() + 8, top() + 28 + i * 18, SIDEBAR - 12, 17)) {
                    tab = TABS[i];
                    search.setText("");
                    resetScroll(0);
                    UiSounds.click();
                    return true;
                }
            }
            if (gridMode() && inside(mx, my, listX(), listY(), windowWidth() - SIDEBAR - 8, listHeight())
                    && MenuGroups.click(this, mx, my, click.button())) {
                return true;
            }
        }
        if (inside(mx, my, listX(), listY(), windowWidth() - (group != null ? 16 : SIDEBAR + 8), listHeight())
                && !gridMode()) {
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                if (inside(mx, my, cardX(i), cardY(i), cardWidth(), CARD)) {
                    Module m = list.get(i);
                    if (m.name().equals("Boost Stats")) {
                        return true;
                    }
                    if (m.slider() == null) {
                        press(m.tab() + "/" + m.name());
                    }
                    if (m.slider() != null) {
                        if (click.button() == 0) {
                            dragged = m;
                            moveSlider(m, mx);
                        }
                    } else if (click.button() == 0 && options.containsKey(m.tab() + "/" + m.name())) {
                        setFocused(null); // печать не должна уходить в поиск под окошком
                        chooser.open(m);
                        UiSounds.click();
                    } else {
                        UiSounds.click();
                        String before = m.value().get();
                        m.click().accept(click.button() == 1 ? -1 : 1);
                        String after = m.value().get();
                        // Карточку показываем только для переключателей.
                        if (!after.equals(before) && (after.equals("ON") || after.equals("OFF"))) {
                            Notifications.show(m.name(), after.equals("ON"));
                        }
                        Config.save();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (closingAt != 0) {
            return true;
        }
        if (HudDrag.drag(client, click.x(), click.y(), width, height)) {
            return true;
        }
        if (dragged != null) {
            moveSlider(dragged, click.x());
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        HudDrag.release(client, width, height);
        if (dragged != null) {
            dragged = null;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (!chooser.isOpen() && closingAt == 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (vertical * 18)));
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (closingAt != 0) {
            return true;
        }
        if (bindingKey) { // Esc — отмена, Delete или Backspace — снять клавишу
            bindingKey = false;
            if (input.key() == GLFW.GLFW_KEY_DELETE || input.key() == GLFW.GLFW_KEY_BACKSPACE) {
                KeyBinds.bindSpawn(null);
            } else if (input.key() != GLFW.GLFW_KEY_ESCAPE) {
                KeyBinds.bindSpawn(input);
            }
            return true;
        }
        if (chooser.isOpen()) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
                chooser.close();
            }
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_ESCAPE && group != null) {
            closeGroup();
            return true;
        }
        // Right Shift всегда; переназначенная клавиша меню — если не идёт набор в поиске.
        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT || !search.isFocused() && KeyBinds.isMenuKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    // Сначала проигрываем анимацию, потом закрываемся по-настоящему.
    @Override
    public void close() {
        if (closingAt == 0) {
            closingAt = System.currentTimeMillis();
            opening.target = 0.94f;
            Config.save();
            UiSounds.close();
        }
    }

    @Override
    public void tick() {
        if (closingAt != 0 && System.currentTimeMillis() - closingAt >= CLOSE_MS) {
            super.close();
        }
    }

    /** Экран могли заменить в обход close(): смерть, выход с сервера, другое окно. */
    @Override
    public void removed() {
        dragged = null;
        HudDrag.release(client, width, height);
        Ui.fade = 1f;
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
