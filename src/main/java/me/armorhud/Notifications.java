package me.armorhud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

/** Стеклянные карточки справа внизу: переключение функций и предупреждения о зельях и броне. */
public class Notifications {
    public static boolean enabled = true;

    private static final long LIFE = 2000;  // мс на экране
    private static final long SLIDE = 320;  // мс на выезд и уход

    private record Note(String name, boolean on, long start) {}

    private static final List<Note> NOTES = new ArrayList<>();

    public static void show(String name, boolean on) {
        if (!enabled) {
            return;
        }
        // Повторное переключение заменяет старую карточку той же функции.
        NOTES.removeIf(note -> note.name().equals(name));
        NOTES.add(new Note(name, on, System.currentTimeMillis()));
        if (NOTES.size() > 4) {
            NOTES.remove(0);
        }
    }

    private static final int ALERT_H = 30, ALERT_MIN_W = 132;

    /** Предупреждение. Строки и ширина считаются один раз, кадры ничего не создают. */
    private static final class Alert {
        final String key, title, detail;
        final ItemStack icon; // null — цветная точка вместо предмета
        final int color;
        final long start, life;
        int width;

        Alert(String key, String title, String detail, ItemStack icon, int color, long life) {
            this.key = key;
            this.title = title;
            this.detail = detail;
            this.icon = icon;
            this.color = color;
            this.life = life;
            this.start = System.currentTimeMillis();
        }
    }

    private static final List<Alert> ALERTS = new ArrayList<>();

    static void alert(String key, String title, String detail, ItemStack icon, int color, long life) {
        dismiss(key);
        ALERTS.add(new Alert(key, title, detail, icon, color, life));
        if (ALERTS.size() > 5) {
            ALERTS.remove(0);
        }
    }

    static void dismiss(String key) {
        for (int i = ALERTS.size() - 1; i >= 0; i--) {
            if (ALERTS.get(i).key.equals(key)) {
                ALERTS.remove(i);
            }
        }
    }

    static void clearAlerts() {
        ALERTS.clear();
    }

    /** Нижняя граница стопки: над клавишами, если они стоят в правом нижнем углу. */
    private static int floor(DrawContext context, MinecraftClient client) {
        int width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        if (Features.keystrokes && client.player != null) {
            int[] keys = HudRenderer.bounds(HudGroup.KEYS, client, width);
            if (keys[0] + keys[2] > width - ALERT_MIN_W && keys[1] > height / 2) {
                return keys[1] - 4;
            }
        }
        return height - 8;
    }

    private static float eased(long age, long life) {
        float shown = Math.min(1f, Math.min(age, life - age) / (float) SLIDE);
        return shown >= 1f ? 1f : 1f - (float) Math.pow(2, -10 * Math.max(0f, shown));
    }

    private static int drawAlerts(DrawContext context, int y, long now) {
        for (int i = ALERTS.size() - 1; i >= 0; i--) {
            Alert a = ALERTS.get(i);
            long age = now - a.start;
            if (age >= a.life) {
                ALERTS.remove(i);
                continue;
            }
            if (a.width == 0) {
                a.width = Math.max(ALERT_MIN_W,
                    Math.max(Fonts.get().getWidth(a.title), Fonts.get().getWidth(a.detail)) + 34);
            }
            int x = context.getScaledWindowWidth() - Math.round((a.width + 6) * eased(age, a.life));
            y -= ALERT_H;
            Ui.panel(context, x, y, a.width, ALERT_H, 8, Theme.rgb(), 0.2f);
            if (a.icon != null) {
                context.drawItem(a.icon, x + 6, y + 6);
            } else {
                Ui.round(context, x + 9, y + 9, 10, 10, 5, a.color);
            }
            context.drawTextWithShadow(Fonts.of(context), a.title, x + 27, y + 5, 0xFFFFFFFF);
            context.drawTextWithShadow(Fonts.of(context), a.detail, x + 27, y + 16, a.color);
            // Полоска таймера снизу убывает вместе с оставшимся временем.
            int bar = Math.round((a.width - 12) * (1f - age / (float) a.life));
            context.fill(x + 6, y + ALERT_H - 3, x + a.width - 6, y + ALERT_H - 2, 0x30FFFFFF);
            context.fill(x + 6, y + ALERT_H - 3, x + 6 + bar, y + ALERT_H - 2, a.color);
            y -= 4;
        }
        return y;
    }

    public static void draw(DrawContext context, MinecraftClient client) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(note -> now - note.start() > LIFE);

        int y = drawAlerts(context, floor(context, client), now);
        for (int i = NOTES.size() - 1; i >= 0; i--) {
            Note note = NOTES.get(i);
            long age = now - note.start();
            float shown = eased(age, LIFE);

            String text = Lang.tr(note.name()) + (Lang.russian ? (note.on() ? ": вкл" : ": выкл") : (note.on() ? " enabled" : " disabled"));
            int width = Fonts.get().getWidth(text) + 22;
            int x = context.getScaledWindowWidth() - Math.round((width + 4) * shown);

            y -= 18;
            Ui.panel(context, x, y, width, 18, 9, Theme.rgb(), 0.2f);
            Ui.round(context, x + 6, y + 6, 6, 6, 3, note.on() ? Theme.accent() : 0xFF6A6674);
            context.drawTextWithShadow(Fonts.of(context), text, x + 16, y + 5, 0xFFFFFFFF);
            y -= 3;
        }
    }

    static void clearAll() {
        NOTES.clear();
        ALERTS.clear();
    }
}
