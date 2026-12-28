package me.armorhud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Всплывающие карточки «включено / выключено» справа внизу. */
public class Notifications {
    public static boolean enabled = true;

    private static final long LIFE = 2000;  // мс на экране
    private static final long SLIDE = 180;  // мс на выезд и уход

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

    public static void draw(DrawContext context, MinecraftClient client) {
        long now = System.currentTimeMillis();
        NOTES.removeIf(note -> now - note.start() > LIFE);

        int y = context.getScaledWindowHeight() - 112;
        for (int i = NOTES.size() - 1; i >= 0; i--) {
            Note note = NOTES.get(i);
            long age = now - note.start();
            float shown = Math.min(1f, Math.min(age, LIFE - age) / (float) SLIDE);

            String text = note.name() + (note.on() ? ": включено" : ": выключено");
            int width = client.textRenderer.getWidth(text) + 22;
            int x = context.getScaledWindowWidth() - Math.round((width + 4) * shown);

            Ui.panel(context, x, y, width, 18, 9, Theme.rgb(), 0.2f);
            Ui.round(context, x + 6, y + 6, 6, 6, 3, note.on() ? Theme.accent() : 0xFF6A6674);
            context.drawTextWithShadow(client.textRenderer, text, x + 16, y + 5, 0xFFFFFFFF);
            y -= 21;
        }
    }
}
