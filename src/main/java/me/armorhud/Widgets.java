package me.armorhud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.screen.ScreenTexts;

/** Свой вид кнопок и ползунков Minecraft: у разных видов разный стиль. */
public class Widgets {
    public static boolean active() {
        if (!MainMenuScreen.enabled || MainMenuScreen.useVanilla) {
            return false;
        }
        var client = net.minecraft.client.MinecraftClient.getInstance();
        var screen = client.currentScreen;
        // Настройки, миры и серверы остаются обычными.
        if (screen instanceof net.minecraft.client.gui.screen.option.OptionsScreen
                || screen instanceof net.minecraft.client.gui.screen.option.GameOptionsScreen) {
            return false;
        }
        return client.world != null || screen != null && screen.getClass().getName().startsWith("me.armorhud");
    }

    public static float ease(float current, boolean on, float seconds) {
        float step = Math.min(1f, seconds * 14f);
        return current + ((on ? 1f : 0f) - current) * step;
    }

    private static int alpha(int a, int rgb) {
        return a << 24 | rgb;
    }

    /** appear: 0..1 после открытия, hover: 0..1 при наведении. */
    public static void button(DrawContext c, ClickableWidget w, float appear, float hover) {
        int x = w.getX(), y = w.getY(), width = w.getWidth(), height = w.getHeight();
        int shown = Math.max(8, Math.round(width * (0.4f + 0.6f * appear)));
        int left = x + (width - shown) / 2;
        String text = w.getMessage().getString();
        boolean main = text.equals(ScreenTexts.DONE.getString()) || text.equals(ScreenTexts.BACK.getString())
            || text.equals(ScreenTexts.CANCEL.getString());

        Ui.glass(c, left, y, shown, height, height / 2, Theme.rgb(), w.active ? hover * appear : 0f);
        if (!w.active) {
            return;
        }
        if (main) {
            // «Готово» и «Назад»: таблетка, которая наливается цветом темы.
            Ui.round(c, left, y, shown, height, height / 2, alpha((int) ((50 + 120 * hover) * appear), Theme.rgb()));
        } else if (w instanceof CyclingButtonWidget<?>) {
            // Переключатели: точка справа и свет, бегущий снизу.
            Ui.round(c, left + shown - 8, y + height / 2 - 2, 4, 4, 2, alpha((int) (255 * appear), Theme.rgb()));
            c.fill(left + 4, y + height - 1, left + 4 + Math.round((shown - 8) * hover), y + height, Theme.accent());
        } else {
            // Обычные кнопки: боковая черта растёт при наведении.
            int bar = Math.round(height * (0.35f + 0.55f * hover));
            c.fill(left + 2, y + (height - bar) / 2, left + 4, y + (height + bar) / 2, Theme.accent());
            
        }
    }

    public static void slider(DrawContext c, ClickableWidget w, double value, float appear, float hover) {
        int x = w.getX(), y = w.getY(), width = w.getWidth(), height = w.getHeight();
        Ui.glass(c, x, y, width, height, height / 2, Theme.rgb(), hover);
        // Заполнение плавно «наезжает» при открытии.
        int filled = (int) Math.round((width - 8) * value * appear);
        c.fill(x + 4, y + 2, x + 4 + filled, y + height - 2, alpha((int) (45 + 45 * hover), Theme.rgb()));
        c.fill(x + 4, y + height - 3, x + width - 4, y + height - 2, 0xFF3A3644);
        c.fill(x + 4, y + height - 3, x + 4 + filled, y + height - 2, Theme.accent());
        int knob = 4 + Math.round(3 * hover);
        Ui.round(c, x + 4 + filled - knob / 2, y + height - 3 - knob / 2, knob, knob, knob / 2, 0xFFFFFFFF);
    }
}
