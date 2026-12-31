package me.armorhud;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerWarningScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/** Главное меню: панорама игры, кнопки белой колонкой слева, стекло проявляется при наведении. */
public class MainMenuScreen extends Screen {
    public static boolean enabled = true;
    /** «Обычное меню» действует до перезапуска игры. */
    public static boolean useVanilla = false;

    private static final String[] BUTTONS = {"Singleplayer", "Multiplayer", "Lumen Settings", "Quit"};
    private static final String[] LINKS = {"Options", "Vanilla Menu"};
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final int BTN_X = 30, BTN_W = 172, BTN_H = 26, BTN_GAP = 10;

    private final float[] hover = new float[BUTTONS.length];
    private final float[] linkHover = new float[LINKS.length];
    private long openedAt = System.currentTimeMillis();
    private long leftAt;
    private long frameAt = System.nanoTime();
    private int pending = -1;
    private static boolean unlocked; // экран с часами показывается раз за запуск
    private static final DateTimeFormatter DATE =
        DateTimeFormatter.ofPattern("EEEE, d MMMM", java.util.Locale.forLanguageTag("ru"));

    public MainMenuScreen() {
        super(Text.literal("Lumen"));
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        pending = -1;
    }

    /** Штатная панорама Minecraft с размытием и чуть плотнее затемнённая. */
    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        super.renderBackground(c, mouseX, mouseY, delta);
        c.fill(0, 0, width, height, 0x58000208);
    }

    private int btnY(int i) {
        return height / 2 - (BUTTONS.length * (BTN_H + BTN_GAP)) / 2 + i * (BTN_H + BTN_GAP);
    }

    /** Пружина: быстро вылетает, чуть перелетает и успокаивается. */
    private static float spring(float t) {
        if (t <= 0f) {
            return 0f;
        }
        return t >= 1f ? 1f : 1f - (float) (Math.exp(-7.0 * t) * Math.cos(10.0 * t));
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float k = Math.min(1f, (System.nanoTime() - frameAt) / 1_000_000_000f * 14f);
        frameAt = System.nanoTime();
        float age = (now - openedAt) / 1000f;
        float exit = pending < 0 ? 0f : Math.min(1f, (now - leftAt) / 220f);

        if (!unlocked) {
            lockScreen(c, now, age);
            return;
        }

        // Пылинки света: три глубины, дальние медленнее и бледнее.
        for (int i = 0; i < 24; i++) {
            float depth = 0.3f + (i % 3) * 0.35f;
            int x = (int) ((i * 97 + Math.sin(age * 0.6 + i) * 8 * depth + 10000) % width);
            int y = height - (int) ((i * 53 + now % 3_600_000 / 1000.0 * 10 * depth) % (height + 8));
            int size = i % 8 == 0 ? 3 : 2;
            int alpha = (int) ((40 + 70 * depth) * (0.6 + 0.4 * Math.sin(age * 2 + i)));
            Ui.round(c, x, y, size, size, 1, alpha << 24 | 0xFFFFFF);
        }

        // Заголовок и версия.
        float titleIn = spring(age / 0.6f);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(BTN_X, 26 - (1 - titleIn) * 12);
        c.getMatrices().scale(2.2f, 2.2f);
        c.drawTextWithShadow(Fonts.of(c), "L U M E N", 0, 0, (int) (255 * titleIn) << 24 | 0xFFFFFF);
        c.getMatrices().popMatrix();
        String version = FabricLoader.getInstance().getModContainer("armorhud")
            .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("58.0.0");
        c.drawTextWithShadow(Fonts.of(c), "Visual Client  •  v" + version, BTN_X, 52,
            (int) (200 * titleIn) << 24 | 0xD8E4F4);
        c.drawTextWithShadow(Fonts.of(c), LocalDateTime.now().format(TIME), width - 44, 16, 0xCCFFFFFF);

        // Колонка кнопок слева: белый текст, стекло проявляется при наведении.
        for (int i = 0; i < BUTTONS.length; i++) {
            float appear = spring((age - 0.12f - i * 0.07f) / 0.55f);
            if (appear <= 0.02f) {
                continue;
            }
            int y = btnY(i);
            boolean over = mouseX >= BTN_X - 10 && mouseX < BTN_X + BTN_W + 10
                && mouseY >= y - 4 && mouseY < y + BTN_H + 4;
            hover[i] += ((over ? 1f : 0f) - hover[i]) * k;
            float h = hover[i];
            c.getMatrices().pushMatrix();
            c.getMatrices().translate((1 - appear) * -48, 0f);
            if (h > 0.02f) {
                Ui.round(c, BTN_X - 12, y - 5, BTN_W + 24, BTN_H + 10, 14, (int) (36 * h) << 24 | 0xFFFFFF);
                Ui.glass(c, BTN_X - 10, y - 4, BTN_W + 20, BTN_H + 8, 13, 0xFFFFFF,
                    Math.min(1f, h + (pending == i ? 1f : 0f)));
                c.fill(BTN_X - 14, y + 4, BTN_X - 12, y + BTN_H - 4, (int) (230 * h) << 24 | Theme.rgb());
            }
            c.getMatrices().pushMatrix();
            c.getMatrices().translate(BTN_X + h * 4, y + (BTN_H - 10) / 2f);
            c.getMatrices().scale(1.15f, 1.15f);
            c.drawTextWithShadow(Fonts.of(c), BUTTONS[i], 0, 0, 0xFFFFFFFF);
            c.getMatrices().popMatrix();
            if (h > 0.05f) {
                int ax = BTN_X + BTN_W - 6 + Math.round(3 * h);
                c.drawTextWithShadow(Fonts.of(c), ">", ax, y + (BTN_H - 9) / 2, (int) (220 * h) << 24 | 0xFFFFFF);
            }
            c.getMatrices().popMatrix();
        }

        // Маленькие ссылки внизу слева.
        int lx = BTN_X;
        for (int i = 0; i < LINKS.length; i++) {
            int w = Fonts.get().getWidth(LINKS[i]);
            int ly = height - 26;
            boolean over = mouseX >= lx && mouseX < lx + w && mouseY >= ly - 2 && mouseY < ly + 11;
            linkHover[i] += ((over ? 1f : 0f) - linkHover[i]) * k;
            float appear = spring((age - 0.5f) / 0.5f);
            int alpha = (int) ((150 + 105 * linkHover[i]) * appear);
            c.drawTextWithShadow(Fonts.of(c), LINKS[i], lx, ly, alpha << 24 | 0xE8F0FA);
            if (linkHover[i] > 0.05f) {
                c.fill(lx, ly + 10, lx + Math.round(w * linkHover[i]), ly + 11,
                    (int) (200 * linkHover[i]) << 24 | Theme.rgb());
            }
            lx += w + 22;
        }
        c.drawTextWithShadow(Fonts.of(c), "Lumen V60 Pro Optimized  •  Fabric 1.21.11",
            width - 8 - Fonts.get().getWidth("Lumen V60 Pro Optimized  •  Fabric 1.21.11"), height - 16, 0x80FFFFFF);

        // Белая вспышка-переход перед открытием следующего экрана.
        if (exit > 0f) {
            c.fill(0, 0, width, height, (int) (110 * exit) << 24 | 0xFFFFFF);
        }
        super.render(c, mouseX, mouseY, delta);
    }

    private void lockScreen(DrawContext c, long now, float age) {
        float in = spring(age / 0.7f);
        int alpha = Math.max(8, Math.min(255, (int) (255 * in)));
        LocalDateTime time = LocalDateTime.now();
        centered(c, time.format(DATE), height * 0.28f, 1.1f, alpha << 24 | 0xFFFFFF);
        centered(c, time.format(TIME), height * 0.28f + 16, 5f, alpha << 24 | 0xFFFFFF);
        centered(c, "Lumen Client", height * 0.28f + 62, 1.3f, alpha << 24 | 0xE8F0FA);
        int pulse = 140 + (int) (80 * Math.sin(now / 500.0));
        centered(c, "Нажмите, чтобы разблокировать", height - 30, 1f, pulse << 24 | 0xFFFFFF);
        Ui.round(c, width / 2 - 36, height - 16, 72, 3, 1, pulse << 24 | 0xFFFFFF);
    }

    private void centered(DrawContext c, String text, float y, float scale, int color) {
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(width / 2f, y);
        c.getMatrices().scale(scale, scale);
        c.drawCenteredTextWithShadow(Fonts.of(c), text, 0, 0, color);
        c.getMatrices().popMatrix();
    }

    private void unlock() {
        unlocked = true;
        openedAt = System.currentTimeMillis();
        UiSounds.click();
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        if (!unlocked) {
            unlock();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (!unlocked) {
            unlock();
            return true;
        }
        if (pending >= 0) {
            return true;
        }
        for (int i = 0; i < BUTTONS.length; i++) {
            int y = btnY(i);
            if (mx >= BTN_X - 10 && mx < BTN_X + BTN_W + 10 && my >= y - 4 && my < y + BTN_H + 4) {
                pending = i;
                leftAt = System.currentTimeMillis();
                UiSounds.click();
                return true;
            }
        }
        int lx = BTN_X;
        for (int i = 0; i < LINKS.length; i++) {
            int w = Fonts.get().getWidth(LINKS[i]);
            int ly = height - 26;
            if (mx >= lx && mx < lx + w && my >= ly - 2 && my < ly + 11) {
                pending = BUTTONS.length + i;
                leftAt = System.currentTimeMillis();
                UiSounds.click();
                return true;
            }
            lx += w + 22;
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
            case 2 -> client.setScreen(new MenuScreen());
            case 3 -> client.scheduleStop();
            case 4 -> client.setScreen(new OptionsScreen(this, client.options));
            default -> {
                useVanilla = true;
                client.setScreen(new net.minecraft.client.gui.screen.TitleScreen(false));
            }
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
