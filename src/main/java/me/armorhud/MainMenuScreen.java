package me.armorhud;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerWarningScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/** Минималистичное главное меню: закат, часы и кнопки. Фон рисуется кодом. */
public class MainMenuScreen extends Screen {
    public static boolean enabled = true;
    /** «Обычное меню» действует до перезапуска игры. */
    public static boolean useVanilla = false;

    private static final String[] BUTTONS = {
        "Одиночная игра", "Сетевая игра", "Настройки", "Lumen", "Обычное меню", "Выход"
    };
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE =
        DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru"));
    private static final int CARD_W = 220, CARD_H = 178;

    private final float[] hover = new float[BUTTONS.length];
    private long openedAt = System.currentTimeMillis();
    private long leftAt;
    private long frameAt = System.nanoTime();
    private int pending = -1;

    public MainMenuScreen() {
        super(Text.literal("Lumen"));
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        pending = -1;
    }

    private int cardX() {
        return (width - CARD_W) / 2;
    }

    private int cardY() {
        return Math.max(2, (height - CARD_H) / 2);
    }

    /** x, y, ширина, высота: две большие кнопки и сетка из четырёх. */
    private int[] box(int i) {
        if (i < 2) {
            return new int[] {cardX() + 10, cardY() + 70 + i * 26, CARD_W - 20, 22};
        }
        int k = i - 2;
        return new int[] {cardX() + 10 + (k % 2) * 102, cardY() + 124 + (k / 2) * 24, 98, 20};
    }

    /** Пружина: быстро вылетает, чуть перелетает и успокаивается. */
    private static float spring(float t) {
        if (t <= 0f) {
            return 0f;
        }
        return t >= 1f ? 1f : 1f - (float) (Math.exp(-7.0 * t) * Math.cos(10.0 * t));
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        Ui.ensureBlur();
        backdrop(c, width, height);
        // Крупные пятна цвета под стеклом: после размытия они переливаются сквозь кнопки.
        double t = System.currentTimeMillis() % 600_000 / 3000.0;
        for (int i = 0; i < 4; i++) {
            int r = height / 5;
            int x = (int) (width * (0.5 + 0.34 * Math.sin(t * 0.27 + i * 1.7)));
            int y = (int) (height * (0.5 + 0.3 * Math.cos(t * 0.21 + i * 2.4)));
            Ui.round(c, x - r, y - r, r * 2, r * 2, r, new int[] {0x90FF9EC4, 0x9079C8FF, 0x90B59CFF, 0x9085F0D8}[i]);
        }
        applyBlur(c);
    }

    /** Общий фон меню: мягкий светлый градиент. */
    public static void backdrop(DrawContext c, int width, int height) {
        c.fillGradient(0, 0, width, height, 0xFFA9BED6, 0xFF44566E);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float k = Math.min(1f, (System.nanoTime() - frameAt) / 1_000_000_000f * 14f);
        frameAt = System.nanoTime();
        float age = (now - openedAt) / 1000f;
        float exit = pending < 0 ? 0f : Math.min(1f, (now - leftAt) / 220f);

        // Снежинки света: три глубины, дальние медленнее и бледнее.
        for (int i = 0; i < 36; i++) {
            float depth = 0.3f + (i % 3) * 0.35f;
            int x = (int) ((i * 97 + Math.sin(age * 0.6 + i) * 8 * depth + 10000) % width);
            int y = height - (int) ((i * 53 + now % 3_600_000 / 1000.0 * 12 * depth) % (height + 8));
            int size = i % 9 == 0 ? 3 : 2;
            int alpha = (int) ((70 + 110 * depth) * (0.6 + 0.4 * Math.sin(age * 2 + i)));
            Ui.round(c, x, y, size, size, 1, alpha << 24 | 0xFFFFFF);
        }

        float in = spring(age / 0.6f);
        float scale = (0.7f + 0.3f * in) * (1f + 0.12f * exit * exit);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(width / 2f, height / 2f + (1f - in) * 40f);
        c.getMatrices().scale(scale, scale);
        c.getMatrices().translate(-width / 2f, -height / 2f);

        int x = cardX(), y = cardY();
        Ui.shadow(c, x, y, CARD_W, CARD_H, 18);
        Ui.round(c, x, y, CARD_W, CARD_H, 18, 0x50384656);
        Ui.glass(c, x, y, CARD_W, CARD_H, 18, 0xFFFFFF, 0.3f);

        // Блик раз в несколько секунд пробегает по верхней кромке.
        float shine = (now % 4200) / 1400f;
        if (shine < 1f) {
            int at = x + 18 + Math.round((CARD_W - 66) * shine);
            int alpha = (int) (220 * Math.sin(Math.PI * shine));
            c.fill(at, y, at + 30, y + 1, alpha << 24 | 0xFFFFFF);
        }

        LocalDateTime time = LocalDateTime.now();
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(width / 2f, y + 10);
        c.getMatrices().scale(3.2f, 3.2f);
        c.drawCenteredTextWithShadow(textRenderer, time.format(TIME), 0, 0, 0xFFFFFFFF);
        c.getMatrices().popMatrix();
        c.drawCenteredTextWithShadow(textRenderer, time.format(DATE), width / 2, y + 40, 0xFFE8F2FF);
        c.drawCenteredTextWithShadow(textRenderer, "L U M E N", width / 2, y + 55, Theme.soft());

        for (int i = 0; i < BUTTONS.length; i++) {
            float appear = spring((age - 0.12f - i * 0.055f) / 0.55f);
            if (appear <= 0.02f) {
                continue;
            }
            hover[i] += ((over(mouseX, mouseY, i) ? 1f : 0f) - hover[i]) * k;
            int[] b = box(i);
            c.getMatrices().pushMatrix();
            c.getMatrices().translate((1f - appear) * (i % 2 == 0 ? -60f : 60f), -2f * hover[i]);
            if (hover[i] > 0.02f) {
                Ui.round(c, b[0] - 2, b[1] - 2, b[2] + 4, b[3] + 4, b[3] / 2 + 2,
                    (int) (60 * hover[i]) << 24 | 0xFFFFFF);
            }
            Ui.glass(c, b[0], b[1], b[2], b[3], b[3] / 2, 0xFFFFFF,
                Math.min(1f, (pending == i ? 1f : hover[i]) + (i < 2 ? 0.2f : 0f)));
            int ix = b[0] + 8, iy = b[1] + b[3] / 2;
            icon(c, i, ix, iy);
            c.drawCenteredTextWithShadow(textRenderer, BUTTONS[i], b[0] + b[2] / 2 + (i < 2 ? 0 : 7),
                iy - 4, 0xFFFFFFFF);
            if (i < 2) {
                int ax = b[0] + b[2] - 14 + Math.round(3 * hover[i]);
                c.drawTextWithShadow(textRenderer, ">", ax, iy - 4, 0xFFFFFFFF);
            }
            c.getMatrices().popMatrix();
        }
        c.getMatrices().popMatrix();

        // Белая вспышка-переход перед открытием следующего экрана.
        if (exit > 0f) {
            c.fill(0, 0, width, height, (int) (110 * exit) << 24 | 0xFFFFFF);
        }
        super.render(c, mouseX, mouseY, delta);
    }

    /** Маленькие значки из прямоугольников: человек, двое, шестерёнка, звезда, окно, выход. */
    private static void icon(DrawContext c, int i, int x, int y) {
        int w = 0xFFFFFFFF;
        switch (i) {
            case 0 -> {
                Ui.round(c, x + 2, y - 5, 4, 4, 2, w);
                Ui.round(c, x, y, 8, 5, 2, w);
            }
            case 1 -> {
                Ui.round(c, x, y - 4, 4, 4, 2, w);
                Ui.round(c, x + 5, y - 4, 4, 4, 2, w);
                Ui.round(c, x - 1, y + 1, 11, 4, 2, w);
            }
            case 2 -> {
                c.fill(x + 3, y - 4, x + 5, y + 4, w);
                c.fill(x, y - 1, x + 8, y + 1, w);
                Ui.round(c, x + 1, y - 3, 6, 6, 3, w);
            }
            case 3 -> {
                c.fill(x + 3, y - 4, x + 4, y + 5, w);
                c.fill(x - 1, y, x + 8, y + 1, w);
                c.fill(x + 2, y - 1, x + 5, y + 2, w);
            }
            case 4 -> {
                c.fill(x, y - 4, x + 8, y - 2, w);
                c.fill(x, y - 2, x + 1, y + 4, w);
                c.fill(x + 7, y - 2, x + 8, y + 4, w);
                c.fill(x, y + 3, x + 8, y + 4, w);
            }
            default -> {
                c.fill(x, y - 4, x + 1, y + 4, w);
                c.fill(x, y - 4, x + 4, y - 3, w);
                c.fill(x, y + 3, x + 4, y + 4, w);
                c.fill(x + 3, y, x + 8, y + 1, w);
                c.fill(x + 6, y - 1, x + 7, y + 2, w);
            }
        }
    }

    private boolean over(double x, double y, int i) {
        int[] b = box(i);
        return x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3];
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (int i = 0; i < BUTTONS.length && pending < 0; i++) {
            if (over(click.x(), click.y(), i)) {
                pending = i;
                leftAt = System.currentTimeMillis();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void tick() {
        if (pending < 0 || System.currentTimeMillis() - leftAt < 200) {
            return;
        }
        int i = pending;
        pending = -1;
        switch (i) {
            case 0 -> client.setScreen(new SelectWorldScreen(this));
            case 1 -> client.setScreen(client.options.skipMultiplayerWarning
                ? new MultiplayerScreen(this) : new MultiplayerWarningScreen(this));
            case 2 -> client.setScreen(new OptionsScreen(this, client.options));
            case 3 -> client.setScreen(new MenuScreen());
            case 4 -> {
                useVanilla = true;
                client.setScreen(new net.minecraft.client.gui.screen.TitleScreen(false));
            }
            default -> client.scheduleStop();
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
