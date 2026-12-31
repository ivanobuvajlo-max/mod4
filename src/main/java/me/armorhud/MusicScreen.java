package me.armorhud;

import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Плеер LiquidGlass: все треки, избранное, плейлисты и панель Now Playing. */
public class MusicScreen extends Screen {
    private static final int W = 320, CARD_H = 22, GAP = 4, BAR_H = 90;
    // Нижние кнопки: Вперемешку, |<, Play, >|, Повтор. Кнопки занимают всю ширину, громкость — отдельной строкой.
    private static final int[] KEY_X = {14, 102, 144, 208, 250}, KEY_W = {80, 34, 56, 34, 56};
    private static final int VOL_X = 70, VOL_W = 236;
    private static final String[] SECTIONS = {"All Tracks", "Favorites", "Playlists"};
    private static final long BIRTH = 450;

    private final Screen parent;
    private final long openedAt = System.currentTimeMillis();
    private long sectionAt = openedAt;
    private TextFieldWidget search, nameField;
    private int section;
    private int scroll;
    private float scrollShown; // плавно догоняет scroll
    private String opened;     // открытый плейлист
    private Path adding;       // трек, для которого выбирают плейлист
    private boolean creating;  // окно создания плейлиста
    private int drag;          // 1 перемотка, 2 громкость, 3 прокрутка
    private boolean focused = true;

    public MusicScreen(Screen parent) {
        super(Text.literal("Music"));
        this.parent = parent;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int panelH() {
        return Math.min(300, height - 8);
    }

    private int top() {
        return (height - panelH()) / 2;
    }

    private int gridTop() {
        return top() + 58;
    }

    private int gridBottom() {
        return top() + panelH() - BAR_H - 4;
    }

    private int barTop() {
        return top() + panelH() - BAR_H;
    }

    @Override
    protected void init() {
        Music.scan();
        Playlists.load();
        String old = search == null ? "" : search.getText();
        search = new TextFieldWidget(Fonts.get(), left() + 14, top() + 43, W - 130, 12, Text.literal("Search"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Search..."));
        search.setText(old);
        search.setChangedListener(s -> scroll = 0);
        addSelectableChild(search);
        if (creating) {
            openCreate();
        }
    }

    private boolean playlistIndex() {
        return section == 2 && opened == null;
    }

    private List<Path> shownTracks;
    private String shownKey;
    private long shownAt;

    /** Фильтр не чаще 10 раз в секунду или сразу при смене раздела и поиска. */
    private List<Path> tracks() {
        String key = section + "|" + opened + "|" + Music.TRACKS.size() + "|" + search.getText();
        long now = System.currentTimeMillis();
        if (shownTracks != null && key.equals(shownKey) && now - shownAt < 100) {
            return shownTracks;
        }
        shownKey = key;
        shownAt = now;
        String q = search.getText().toLowerCase();
        shownTracks = Music.TRACKS.stream()
            .filter(p -> section != 1 || Playlists.favorite(p))
            .filter(p -> section != 2 || Playlists.contains(opened, p))
            .filter(p -> Music.name(p).toLowerCase().contains(q))
            .toList();
        return shownTracks;
    }

    private int count() {
        return playlistIndex() ? Playlists.names().size() : tracks().size();
    }

    private int columns() {
        return playlistIndex() ? 1 : 2;
    }

    private int cellH() {
        return playlistIndex() ? 22 : CARD_H;
    }

    /** Прямоугольник карточки номер i: x, y, ширина, высота. */
    private int[] cell(int i) {
        int w = (W - 24 - GAP * (columns() - 1)) / columns();
        return new int[] {left() + 12 + i % columns() * (w + GAP),
            gridTop() + i / columns() * (cellH() + GAP) - Math.round(scrollShown), w, cellH()};
    }

    private static float expo(float t) {
        return t >= 1f ? 1f : t <= 0f ? 0f : 1f - (float) Math.pow(2, -10 * t);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void button(DrawContext c, int x, int y, int w, String label, boolean on, int mx, int my) {
        MenuStyle.card(c, x, y, w, 15, in(mx, my, x, y, w, 15) ? 1f : 0f, on ? 1f : 0f);
        MenuPaint.Label fitted = MenuPaint.label(c, label, w - 6, 0.85f);
        c.enableScissor(x + 1, y, x + w - 1, y + 15); // подпись не выходит за свою кнопку
        fitted.draw(c, x + (w - fitted.width()) / 2f, y + 4, 0xFFFFFFFF);
        c.disableScissor();
    }

    /** Обрезает строку с «...», чтобы она не выходила за maxWidth. */
    private static String clip(TextRenderer font, String text, int max) {
        if (Txt.width(font, text) <= max) {
            return text;
        }
        return font.trimToWidth(text, Math.max(0, max - font.getWidth("..."))).stripTrailing() + "...";
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        // Вернулись в игру из проводника: перечитываем папку.
        boolean active = client.isWindowFocused();
        if (active && !focused) {
            Music.scan();
        }
        focused = active;
        float born = expo((now - openedAt) / (float) BIRTH);
        boolean modal = creating || adding != null;
        int mx = modal ? -1 : mouseX, my = modal ? -1 : mouseY;
        int x = left(), y = top(), h = panelH();

        c.getMatrices().pushMatrix();
        c.getMatrices().translate(width / 2f, height / 2f);
        c.getMatrices().scale(0.90f + 0.10f * born, 0.90f + 0.10f * born);
        c.getMatrices().translate(-width / 2f, -height / 2f);

        MenuStyle.window(c, x, y, W, h, mouseX, mouseY); // тот же стиль, что и у ClickGUI
        c.drawTextWithShadow(Fonts.of(c), "Music  (" + Music.TRACKS.size() + ")", x + 12, y + 8, 0xFFFFFFFF);
        button(c, x + W - 100, y + 4, 42, "Folder", false, mx, my);
        button(c, x + W - 54, y + 4, 42, "Scan", false, mx, my);
        for (int i = 0; i < SECTIONS.length; i++) {
            button(c, x + 12 + i * 99, y + 22, 96, SECTIONS[i], section == i, mx, my);
        }
        MenuStyle.card(c, x + 8, y + 40, W - 118, 15, 0f, 0f);
        search.render(c, mx, my, delta);
        if (section == 2) {
            button(c, x + W - 106, y + 40, 94, opened == null ? "+ Create Playlist" : "< Back", false, mx, my);
        }

        int rows = (count() + columns() - 1) / columns();
        int max = Math.max(0, rows * (cellH() + GAP) - (gridBottom() - gridTop()));
        scroll = Math.max(0, Math.min(scroll, max));
        scrollShown = me.armorhud.render.AnimationEngine.smooth(scrollShown, scroll, 14f,
            me.armorhud.render.AnimationEngine.delta());

        c.enableScissor(x + 6, gridTop(), x + W - 6, gridBottom());
        List<String> names = Playlists.names();
        List<Path> list = playlistIndex() ? List.of() : tracks();
        for (int i = 0; i < count(); i++) {
            int[] r = cell(i);
            if (r[1] + r[3] < gridTop() || r[1] > gridBottom()) {
                continue;
            }
            // Каскад: каждая следующая карточка стартует чуть позже.
            float k = expo((now - sectionAt - Math.min(i, 9) * 35L) / 420f);
            c.getMatrices().pushMatrix();
            c.getMatrices().translate(0f, (1f - k) * 18f);
            boolean over = in(mx, my, r[0], r[1], r[2], r[3]);
            if (playlistIndex()) {
                String name = names.get(i);
                MenuStyle.card(c, r[0], r[1], r[2], r[3], over ? 1f : 0f, 0f);
                c.drawTextWithShadow(Fonts.of(c), clip(Fonts.of(c), name, r[2] - 78), r[0] + 8, r[1] + 7, 0xFFFFFFFF);
                c.drawTextWithShadow(Fonts.of(c), String.valueOf(Playlists.size(name)), r[0] + r[2] - 40, r[1] + 7, 0xFFB8C4D8);
                c.drawTextWithShadow(Fonts.of(c), "x", r[0] + r[2] - 14, r[1] + 7, 0xFFFF8090);
            } else {
                Path track = list.get(i);
                boolean playing = track.equals(Music.current);
                MenuStyle.card(c, r[0], r[1], r[2], r[3], over ? 1f : 0f, playing ? 1f : 0f);
                String name = clip(Fonts.of(c), Music.name(track), r[2] - 34);
                c.drawTextWithShadow(Fonts.of(c), name, r[0] + 18, r[1] + 7, 0xFFFFFFFF);
                boolean fav = Playlists.favorite(track);
                c.drawTextWithShadow(Fonts.of(c), fav ? "\u2665" : "\u2661", r[0] + r[2] - 13, r[1] + 7,
                    fav ? 0xFFFF5C8A : 0xFFB8C4D8);
                c.drawTextWithShadow(Fonts.of(c), "+", r[0] + 7, r[1] + 7, 0xFFB8C4D8);
            }
            c.getMatrices().popMatrix();
        }
        c.disableScissor();
        if (max > 0) { // полоса прокрутки: видно, что список продолжается
            int track = gridBottom() - gridTop();
            int knob = Math.max(12, track * track / (track + max));
            Ui.round(c, x + W - 8, gridTop(), 3, track, 1, 0x30FFFFFF);
            Ui.round(c, x + W - 8, gridTop() + Math.round((track - knob) * Math.min(1f, scrollShown / max)),
                3, knob, 1, Theme.accent());
        }
        if (count() == 0) {
            String empty = section == 1 ? "No favorites yet" : playlistIndex() ? "No playlists yet"
                : section == 2 ? "Add tracks with + on their cards" : "Drag mp3, ogg or wav files here";
            c.drawCenteredTextWithShadow(Fonts.of(c), empty, width / 2, gridTop() + 16, 0xFFE0E8F4);
        }

        nowPlaying(c, mx, my);
        c.getMatrices().popMatrix();
        if (modal) {
            drawModal(c, mouseX, mouseY, delta);
        }
    }

    private void nowPlaying(DrawContext c, int mx, int my) {
        int x = left(), y = barTop();
        MenuStyle.card(c, x + 6, y, W - 12, BAR_H - 6, 0f, 0f);
        String name = Music.current == null ? "Nothing playing" : Music.name(Music.current);
        c.drawTextWithShadow(Fonts.of(c), "\u266a " + clip(Fonts.of(c), name, W - 40 - Fonts.of(c).getWidth("\u266a ")), x + 14, y + 6, 0xFFFFFFFF);
        Ui.round(c, x + 14, y + 20, W - 28, 4, 2, 0x50FFFFFF);
        Ui.round(c, x + 14, y + 20, Math.max(4, (int) ((W - 28) * Music.progress())), 4, 2, 0xFFFFFFFF);
        String[] labels = {"Shuffle", "|<", Music.current == null || Music.paused() ? "Play" : "Pause", ">|", "Repeat"};
        for (int i = 0; i < 5; i++) {
            button(c, x + KEY_X[i], y + 30, KEY_W[i], labels[i], i == 0 && Music.shuffle || i == 4 && Music.repeat, mx, my);
        }
        c.drawTextWithShadow(Fonts.of(c), "Vol " + Music.volume + "%", x + 14, y + 53, 0xFFD0DCEC);
        Ui.round(c, x + VOL_X, y + 55, VOL_W, 4, 2, 0x50000000);
        Ui.round(c, x + VOL_X, y + 55, Math.max(4, VOL_W * Music.volume / 100), 4, 2, Theme.accent());
        if (!Music.error.isEmpty()) {
            c.drawTextWithShadow(Fonts.of(c), clip(Fonts.of(c), Music.error, W - 28), x + 14, y + 69, 0xFFFF8090);
        }
    }

    private void drawModal(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x90000010);
        int x = width / 2 - 100, y = height / 2 - 70;
        c.createNewRootLayer();
        Ui.round(c, x, y, 200, 140, 12, 0xF00D0F16); // плотная подложка: список под окном не просвечивает
        MenuStyle.window(c, x, y, 200, 140, mx, my);
        if (creating) {
            c.drawTextWithShadow(Fonts.of(c), "New playlist", x + 12, y + 14, 0xFFFFFFFF);
            MenuStyle.card(c, x + 12, y + 46, 176, 18, 0f, 0f);
            nameField.render(c, mx, my, delta);
            button(c, x + 12, y + 108, 85, "Cancel", false, mx, my);
            button(c, x + 103, y + 108, 85, "Create", true, mx, my);
            return;
        }
        c.drawTextWithShadow(Fonts.of(c), "Add to playlist", x + 12, y + 10, 0xFFFFFFFF);
        List<String> names = Playlists.names();
        int first = Math.max(0, Math.min(modalScroll, names.size() - 5));
        for (int i = first; i < names.size() && i < first + 5; i++) {
            boolean has = Playlists.contains(names.get(i), adding);
            button(c, x + 12, y + 24 + (i - first) * 17, 176,
                clip(Fonts.get(), names.get(i), 150), has, mx, my);
        }
        if (names.isEmpty()) {
            c.drawTextWithShadow(Fonts.of(c), "Create a playlist first", x + 12, y + 40, 0xFFB8C4D8);
        }
        button(c, x + 12, y + 116, 176, "Done", false, mx, my);
    }

    private int modalScroll;

    private void openCreate() {
        creating = true;
        nameField = new TextFieldWidget(Fonts.get(), width / 2 - 82, height / 2 - 19, 164, 12, Text.literal("Name"));
        nameField.setDrawsBackground(false);
        nameField.setMaxLength(32);
        addSelectableChild(nameField);
        setFocused(nameField);
    }

    private void closeModal() {
        if (nameField != null) {
            remove(nameField);
        }
        nameField = null;
        creating = false;
        adding = null;
        setFocused(null);
    }

    private void confirmCreate() {
        if (Playlists.create(nameField.getText())) {
            closeModal();
            sectionAt = System.currentTimeMillis();
        }
    }

    private void show(int next) {
        section = next;
        opened = null;
        scroll = 0;
        sectionAt = System.currentTimeMillis();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = left(), y = top();
        if (creating) {
            int bx = width / 2 - 100, by = height / 2 - 70;
            if (in(mx, my, bx + 12, by + 108, 85, 15)) {
                closeModal();
            } else if (in(mx, my, bx + 103, by + 108, 85, 15)) {
                confirmCreate();
            } else {
                super.mouseClicked(click, doubled);
            }
            return true;
        }
        if (adding != null) {
            int bx = width / 2 - 100, by = height / 2 - 70;
            List<String> names = Playlists.names();
            int first = Math.max(0, Math.min(modalScroll, names.size() - 5));
            for (int i = first; i < names.size() && i < first + 5; i++) {
                if (in(mx, my, bx + 12, by + 24 + (i - first) * 17, 176, 15)) {
                    Playlists.toggle(names.get(i), adding);
                    return true;
                }
            }
            if (in(mx, my, bx + 12, by + 116, 176, 15)) {
                closeModal();
            }
            return true;
        }
        if (in(mx, my, x + W - 100, y + 4, 42, 15)) {
            Music.scan();
            Util.getOperatingSystem().open(Music.folder().toFile());
            return true;
        }
        if (in(mx, my, x + W - 54, y + 4, 42, 15)) {
            Music.scan();
            return true;
        }
        for (int i = 0; i < SECTIONS.length; i++) {
            if (in(mx, my, x + 12 + i * 99, y + 22, 96, 15)) {
                show(i);
                UiSounds.click();
                return true;
            }
        }
        if (section == 2 && in(mx, my, x + W - 106, y + 40, 94, 15)) {
            if (opened == null) {
                openCreate();
            } else {
                show(2);
            }
            return true;
        }
        if (my >= gridTop() && my < gridBottom()) {
            List<String> names = Playlists.names();
            List<Path> list = playlistIndex() ? List.of() : tracks();
            for (int i = 0; i < count(); i++) {
                int[] r = cell(i);
                if (!in(mx, my, r[0], r[1], r[2], r[3])) {
                    continue;
                }
                if (playlistIndex()) {
                    if (mx >= r[0] + r[2] - 22) {
                        Playlists.delete(names.get(i));
                    } else {
                        opened = names.get(i);
                        scroll = 0;
                        sectionAt = System.currentTimeMillis();
                    }
                } else if (in(mx, my, r[0] + r[2] - 18, r[1], 18, 18)) {
                    Playlists.toggleFavorite(list.get(i));
                } else if (in(mx, my, r[0], r[1], 18, 18)) {
                    adding = list.get(i);
                    modalScroll = 0;
                } else {
                    Music.QUEUE.clear();
                    Music.QUEUE.addAll(list);
                    Music.play(list.get(i));
                }
                UiSounds.click();
                return true;
            }
        }
        if (in(mx, my, x + W - 12, gridTop(), 12, gridBottom() - gridTop())) {
            drag = 3;
            slideList(my);
            return true;
        }
        int by = barTop();
        for (int i = 0; i < 5; i++) {
            if (in(mx, my, x + KEY_X[i], by + 30, KEY_W[i], 15)) {
                switch (i) {
                    case 0 -> Music.shuffle = !Music.shuffle;
                    case 1 -> Music.skip(-1);
                    case 2 -> {
                        if (Music.current == null) {
                            Music.skip(1);
                        } else {
                            Music.toggle();
                        }
                    }
                    case 3 -> Music.skip(1);
                    default -> Music.repeat = !Music.repeat;
                }
                UiSounds.click();
                Config.save();
                return true;
            }
        }
        drag = in(mx, my, x + 14, by + 16, W - 28, 12) ? 1 : in(mx, my, x + VOL_X, by + 50, VOL_W, 14) ? 2 : 0;
        if (drag != 0) {
            slide(mx);
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    private void slideList(double my) {
        int rows = (count() + columns() - 1) / columns();
        int max = Math.max(0, rows * (cellH() + GAP) - (gridBottom() - gridTop()));
        scroll = (int) (Math.max(0, Math.min(1, (my - gridTop()) / (gridBottom() - gridTop()))) * max);
    }

    private void slide(double mx) {
        if (drag == 1) {
            Music.seek((float) ((mx - left() - 14) / (W - 28)));
        } else if (drag == 2) {
            Music.volume = (int) Math.max(0, Math.min(100, (mx - left() - VOL_X) / VOL_W * 100));
        }
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (drag == 3) {
            slideList(click.y());
            return true;
        }
        if (drag != 0) {
            slide(click.x());
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (drag == 2) {
            Config.save();
        }
        drag = 0;
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (creating || adding != null) {
            if (input.key() == 256) {
                closeModal();
                return true;
            }
            if (creating && (input.key() == 257 || input.key() == 335)) {
                confirmCreate();
                return true;
            }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (adding != null) {
            modalScroll = Math.max(0, Math.min(Playlists.names().size() - 5, modalScroll - (int) Math.signum(vertical)));
        } else if (mouseY >= barTop()) {
            Music.volume = Math.max(0, Math.min(100, Music.volume + (vertical > 0 ? 5 : -5)));
        } else if (!creating) {
            scroll -= (int) (vertical * (CARD_H + GAP));
        }
        return true;
    }

    @Override
    public void onFilesDropped(List<Path> files) {
        Music.add(files);
        show(0);
    }

    @Override
    public void close() {
        Config.save();
        UiSounds.close();
        client.setScreen(parent);
    }
}
