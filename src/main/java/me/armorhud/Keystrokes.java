package me.armorhud;

import me.armorhud.render.AnimationEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;

/** Стеклянные клавиши движения и кнопки мыши с CPS; нажатие плавно загорается цветом темы. */
public class Keystrokes {
    private static final Clicks LEFT = new Clicks();
    private static final Clicks RIGHT = new Clicks();

    /** Считает нажатия за последнюю секунду в кольцевом буфере: без объектов на щелчок. */
    private static class Clicks {
        private final long[] times = new long[64];
        private int head, size;
        private boolean wasDown;

        int update(boolean down) {
            long now = System.currentTimeMillis();
            if (down && !wasDown) {
                if (size == times.length) {
                    head = (head + 1) % times.length;
                    size--;
                }
                times[(head + size++) % times.length] = now;
            }
            wasDown = down;
            while (size > 0 && now - times[head] > 1000) {
                head = (head + 1) % times.length;
                size--;
            }
            return size;
        }
    }

    private static final Memo LEFT_TEXT = new Memo(), RIGHT_TEXT = new Memo();
    private static final float[] GLOW = new float[7];

    private static String count(Memo memo, String prefix, int value) {
        if (memo.stale(value)) {
            memo.text = prefix + value;
        }
        return memo.text;
    }

    public static void draw(DrawContext context, MinecraftClient client) {
        GameOptions options = client.options;
        int x = context.getScaledWindowWidth() - 66;
        int y = context.getScaledWindowHeight() - 86;

        key(context, 0, x + 21, y, 20, "W", options.forwardKey);
        key(context, 1, x, y + 21, 20, "A", options.leftKey);
        key(context, 2, x + 21, y + 21, 20, "S", options.backKey);
        key(context, 3, x + 42, y + 21, 20, "D", options.rightKey);
        key(context, 4, x, y + 42, 62, "", options.jumpKey);
        context.fill(x + 19, y + 51, x + 43, y + 52, 0xFFFFFFFF); // пробел

        int left = LEFT.update(options.attackKey.isPressed());
        int right = RIGHT.update(options.useKey.isPressed());
        key(context, 5, x, y + 63, 30, count(LEFT_TEXT, "LMB ", left), options.attackKey);
        key(context, 6, x + 32, y + 63, 30, count(RIGHT_TEXT, "RMB ", right), options.useKey);
    }

    private static void key(DrawContext context, int index, int x, int y, int width,
            String label, KeyBinding binding) {
        float glow = AnimationEngine.smooth(GLOW[index], binding.isPressed() ? 1f : 0f, 18f, AnimationEngine.delta());
        GLOW[index] = glow;
        MenuStyle.hud(context, x, y, width, 19, 6);
        if (glow > 0.01f) {
            Ui.round(context, x, y, width, 19, 6, (int) (200 * glow) << 24 | Theme.rgb());
        }
        if (!label.isEmpty()) {
            // «RMB 12» шире клавиши — подпись сжимается под неё.
            int w = Txt.width(Fonts.get(), label);
            float scale = Math.min(1f, (width - 3) / (float) Math.max(1, w));
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(x + width / 2f, y + 9.5f);
            context.getMatrices().scale(scale, scale);
            Txt.draw(context, Fonts.of(context), label, -w / 2, -4, 0xFFFFFFFF);
            context.getMatrices().popMatrix();
        }
    }
}
