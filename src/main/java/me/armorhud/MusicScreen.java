package me.armorhud;

import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Окно плеера: поиск, список и кнопки управления. */
public class MusicScreen extends Screen {
    private static final int W = 260, ROW = 18;
    private static final String[] CONTROLS = {"<<", "Пауза", ">>", "Стоп", "Микс", "Папка", "Обновить"};
    private static final int[] SIZES = {24, 40, 24, 30, 36, 40, 54};

    private final Screen parent;
    private TextFieldWidget search;
    private int scroll;

    public MusicScreen(Screen parent) {
        super(Text.literal("Музыка"));
        this.parent = parent;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return Math.max(4, height / 2 - 112);
    }

    private int rows() {
        return Math.max(3, Math.min(8, (height - 90) / ROW));
    }

    private int bottom() {
        return top() + 40 + rows() * ROW;
    }

    @Override
    protected void init() {
        Music.scan();
        search = new TextFieldWidget(textRenderer, left() + 14, top() + 24, W - 28, 12, Text.literal("Поиск"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Поиск трека..."));
        search.setChangedListener(s -> scroll = 0);
        addDrawableChild(search);
    }

    private List<Path> found() {
        String q = search.getText().toLowerCase();
        return Music.TRACKS.stream().filter(p -> Music.name(p).toLowerCase().contains(q)).toList();
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        int x = left(), y = top(), h = bottom() - y + 46;
        Ui.shadow(c, x, y, W, h, 14);
        Ui.round(c, x, y, W, h, 14, 0x70303C4E);
        Ui.glass(c, x, y, W, h, 14, 0xFFFFFF, 0.2f);
        c.drawTextWithShadow(textRenderer, "Музыка  (" + Music.TRACKS.size() + ")", x + 12, y + 8, 0xFFFFFFFF);
        Ui.glass(c, x + 8, y + 19, W - 16, 17, 8, 0xFFFFFF, 0f);

        List<Path> list = found();
        scroll = Math.max(0, Math.min(scroll, list.size() - rows()));
        for (int i = 0; i < rows() && scroll + i < list.size(); i++) {
            Path track = list.get(scroll + i);
            int ry = y + 40 + i * ROW;
            boolean over = mouseX >= x + 8 && mouseX < x + W - 8 && mouseY >= ry && mouseY < ry + ROW - 2;
            boolean playing = track.equals(Music.current);
            if (over || playing) {
                Ui.round(c, x + 8, ry, W - 16, ROW - 2, 7, playing ? 0x60FFFFFF : 0x30FFFFFF);
            }
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(Music.name(track), W - 34),
                x + 16, ry + 4, 0xFFFFFFFF);
        }
        if (list.isEmpty()) {
            c.drawCenteredTextWithShadow(textRenderer,
                Music.TRACKS.isEmpty() ? "Нажми «Папка» и положи туда .ogg или .wav" : "Ничего не найдено",
                width / 2, y + 56, 0xFFE0E8F4);
        }

        int by = bottom() + 4;
        Ui.round(c, x + 12, by, W - 24, 3, 1, 0x50FFFFFF);
        Ui.round(c, x + 12, by, Math.max(3, (int) ((W - 24) * Music.progress())), 3, 1, 0xFFFFFFFF);
        int bx = x + 6;
        for (int i = 0; i < CONTROLS.length; i++) {
            boolean on = i == 4 && Music.shuffle;
            boolean over = mouseX >= bx && mouseX < bx + SIZES[i] && mouseY >= by + 8 && mouseY < by + 23;
            Ui.glass(c, bx, by + 8, SIZES[i], 15, 7, 0xFFFFFF, over || on ? 1f : 0f);
            String label = i == 1 && Music.paused() ? "Играть" : CONTROLS[i];
            c.drawCenteredTextWithShadow(textRenderer, label, bx + SIZES[i] / 2, by + 12, 0xFFFFFFFF);
            bx += SIZES[i];
        }
        c.drawCenteredTextWithShadow(textRenderer,
            Music.error.isEmpty() ? "Громкость " + Music.volume + "% (колесо внизу окна)" : Music.error,
            width / 2, by + 27, 0xFFD0DCEC);
        super.render(c, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int x = left(), by = bottom() + 4;
        double mx = click.x(), my = click.y();
        List<Path> list = found();
        for (int i = 0; i < rows() && scroll + i < list.size(); i++) {
            int ry = top() + 40 + i * ROW;
            if (mx >= x + 8 && mx < x + W - 8 && my >= ry && my < ry + ROW - 2) {
                Music.play(list.get(scroll + i));
                return true;
            }
        }
        int bx = x + 6;
        for (int i = 0; i < CONTROLS.length; i++) {
            if (mx >= bx && mx < bx + SIZES[i] && my >= by + 8 && my < by + 23) {
                switch (i) {
                    case 0 -> Music.skip(-1);
                    case 1 -> Music.toggle();
                    case 2 -> Music.skip(1);
                    case 3 -> Music.stop();
                    case 4 -> Music.shuffle = !Music.shuffle;
                    case 5 -> Util.getOperatingSystem().open(Music.folder().toFile());
                    default -> Music.scan();
                }
                return true;
            }
            bx += SIZES[i];
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (mouseY >= bottom()) {
            Music.volume = Math.max(0, Math.min(100, Music.volume + (vertical > 0 ? 5 : -5)));
        } else {
            scroll -= (int) Math.signum(vertical);
        }
        return true;
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }
}
