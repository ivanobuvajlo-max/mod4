package me.armorhud;

import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;

/** Нажатые клавиши движения и кнопки мыши с CPS. */
public class Keystrokes {
    private static final Clicks LEFT = new Clicks();
    private static final Clicks RIGHT = new Clicks();

    /** Считает нажатия за последнюю секунду. */
    private static class Clicks {
        private final ArrayDeque<Long> times = new ArrayDeque<>();
        private boolean wasDown;

        int update(boolean down) {
            long now = System.currentTimeMillis();
            if (down && !wasDown) {
                times.addLast(now);
            }
            wasDown = down;
            while (!times.isEmpty() && now - times.peekFirst() > 1000) {
                times.removeFirst();
            }
            return times.size();
        }
    }

    public static void draw(DrawContext context, MinecraftClient client) {
        GameOptions options = client.options;
        int x = context.getScaledWindowWidth() - 66;
        int y = context.getScaledWindowHeight() - 86;

        key(context, client, x + 21, y, 20, "W", options.forwardKey);
        key(context, client, x, y + 21, 20, "A", options.leftKey);
        key(context, client, x + 21, y + 21, 20, "S", options.backKey);
        key(context, client, x + 42, y + 21, 20, "D", options.rightKey);
        key(context, client, x, y + 42, 62, "___", options.jumpKey);

        int left = LEFT.update(options.attackKey.isPressed());
        int right = RIGHT.update(options.useKey.isPressed());
        key(context, client, x, y + 63, 30, "Л " + left, options.attackKey);
        key(context, client, x + 32, y + 63, 30, "П " + right, options.useKey);
    }

    private static void key(DrawContext context, MinecraftClient client, int x, int y, int width,
            String label, KeyBinding binding) {
        boolean down = binding.isPressed();
        Ui.panel(context, x, y, width, 19, 6, down ? Theme.rgb() : 0xFFFFFF, down ? 1f : 0f);
        if (down) {
            Ui.round(context, x, y, width, 19, 6, 0x90000000 | Theme.rgb());
        }
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + width / 2, y + 6, 0xFFFFFFFF);
    }
}
