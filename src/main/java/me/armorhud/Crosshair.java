package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.entity.LivingEntity;

/** Настраиваемый прицел в центре экрана. */
public class Crosshair {
    public static final String[] PRESET_NAMES = {"Классика", "Точка", "Снайпер", "Кольцо", "Крупный", "Неон"};
    // форма, цвет, размер, отступ, толщина
    private static final int[][] PRESETS = {
        {0, 1, 4, 2, 1}, {1, 2, 2, 0, 2}, {3, 5, 9, 4, 1}, {2, 3, 5, 2, 1}, {0, 1, 8, 3, 3}, {3, 4, 5, 2, 2}
    };
    private static int preset = 0;

    public static String presetName() {
        return PRESET_NAMES[preset];
    }

    public static void preset(int direction) {
        preset = Math.floorMod(preset + direction, PRESETS.length);
        int[] p = PRESETS[preset];
        Extras.shape = p[0];
        Extras.color = p[1];
        Extras.size = p[2];
        Extras.gap = p[3];
        Extras.thickness = p[4];
        Extras.crosshair = true;
    }

    public static final String[] SHAPES = {"Крест", "Точка", "Круг", "Крест+точка"};
    public static final String[] COLOR_NAMES = {"Фиолетовый", "Белый", "Зелёный", "Голубой", "Розовый", "Красный"};
    private static final int[] COLORS = {0xFFB34DFF, 0xFFFFFFFF, 0xFF4DFF6A, 0xFF3DE0FF, 0xFFFF4DA6, 0xFFFF3040};

    public static void draw(DrawContext context) {
        int x = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() / 2;
        int color = COLORS[Extras.color];
        // targetedEntity — то, что игра и так считает целью в пределах досягаемости.
        if (Style.targetColor && MinecraftClient.getInstance().targetedEntity instanceof LivingEntity) {
            color = 0xFFFF3040;
        }

        if (Extras.shape == 0 || Extras.shape == 3) {
            drawCross(context, x, y, color);
        }
        if (Extras.shape == 1 || Extras.shape == 3) {
            drawDot(context, x, y, color);
        }
        if (Extras.shape == 2) {
            drawCircle(context, x, y, color);
        }
    }

    /** Полоска перезарядки удара. Уважает настройку «Индикатор атаки» в игре. */
    public static void drawCooldown(DrawContext context, MinecraftClient client) {
        if (!Extras.indicator || client.player == null
                || client.options.getAttackIndicator().getValue() != AttackIndicator.CROSSHAIR) {
            return;
        }
        float progress = client.player.getAttackCooldownProgress(0f);
        if (progress >= 1f) {
            return;
        }
        int x = context.getScaledWindowWidth() / 2 - 8;
        int y = context.getScaledWindowHeight() / 2 + Extras.size + Extras.gap + 5;
        context.fill(x, y, x + 16, y + 2, 0x90101018);
        context.fill(x, y, x + (int) (16 * progress), y + 2, COLORS[Extras.color]);
    }

    private static void drawCross(DrawContext context, int x, int y, int color) {
        int start = -Extras.thickness / 2;
        int end = start + Extras.thickness;
        int gap = Extras.gap;
        int size = Extras.size;

        context.fill(x - gap - size, y + start, x - gap, y + end, color);             // левая
        context.fill(x + gap + 1, y + start, x + gap + 1 + size, y + end, color);     // правая
        context.fill(x + start, y - gap - size, x + end, y - gap, color);             // верхняя
        context.fill(x + start, y + gap + 1, x + end, y + gap + 1 + size, color);     // нижняя
    }

    private static void drawDot(DrawContext context, int x, int y, int color) {
        int start = -Extras.thickness / 2;
        int end = start + Extras.thickness;
        context.fill(x + start, y + start, x + end, y + end, color);
    }

    private static void drawCircle(DrawContext context, int x, int y, int color) {
        int radius = Extras.size + Extras.gap;

        // Круг складывается из 64 маленьких квадратов.
        for (int i = 0; i < 64; i++) {
            double angle = Math.PI * 2 * i / 64;
            int pointX = x + (int) Math.round(Math.cos(angle) * radius);
            int pointY = y + (int) Math.round(Math.sin(angle) * radius);
            context.fill(pointX, pointY, pointX + Extras.thickness, pointY + Extras.thickness, color);
        }
    }
}
