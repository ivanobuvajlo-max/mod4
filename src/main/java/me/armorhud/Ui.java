package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Общие элементы интерфейса. Скругления берутся из готовых картинок: всего несколько вызовов на фигуру. */
public class Ui {
    private static final Identifier DISC = Identifier.of("armorhud", "textures/ui/disc.png");
    private static final Identifier RIM = Identifier.of("armorhud", "textures/ui/rim.png");

    /** Прозрачность открывающегося меню, 0..1. Вне меню всегда 1. */
    static float fade = 1f;

    static int faded(int argb) {
        return fade >= 1f ? argb : (int) ((argb >>> 24) * fade) << 24 | argb & 0xFFFFFF;
    }

    /** Мягкая рассеянная тень: несколько слоёв, чем дальше от края, тем слабее. */
    public static void shadow(DrawContext context, int x, int y, int width, int height, int radius) {
        if (Polish.lite()) {
            return;
        }
        int layers = height <= 20 ? 2 : 4;
        for (int i = layers; i >= 1; i--) {
            int spread = i * 2;
            round(context, x - spread, y - spread + 3, width + spread * 2, height + spread * 2, radius + spread,
                (24 - i * 4) << 24);
        }
    }

    public static void round(DrawContext c, int x, int y, int width, int height, int radius, int color) {
        color = faded(color);
        if (color >>> 24 == 0 || width <= 0 || height <= 0) {
            return; // невидимое не отправляем на отрисовку
        }
        radius = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        if (radius <= 1) {
            c.fill(x, y, x + width, y + height, color);
            return;
        }
        corners(c, DISC, x, y, width, height, radius, color);
        // Пустые полосы не создаём: у «таблеток» и кружков часть из них нулевого размера.
        if (height == radius * 2) {
            if (width > radius * 2) {
                c.fill(x + radius, y, x + width - radius, y + height, color);
            }
            return;
        }
        c.fill(x, y + radius, x + width, y + height - radius, color);
        if (width > radius * 2) {
            c.fill(x + radius, y, x + width - radius, y + radius, color);
            c.fill(x + radius, y + height - radius, x + width - radius, y + height, color);
        }
    }

    private static void corners(DrawContext c, Identifier texture, int x, int y, int width, int height,
            int r, int color) {
        for (int i = 0; i < 4; i++) {
            int right = i & 1, bottom = i >> 1;
            c.drawTexture(RenderPipelines.GUI_TEXTURED, texture,
                x + right * (width - r), y + bottom * (height - r), right * 64f, bottom * 64f,
                r, r, 64, 64, 128, 128, color);
        }
    }

    /** Жидкое стекло: прозрачная основа, мягкий оттенок, отсвет по краю и блики на скруглениях. */
    public static void glass(DrawContext c, int x, int y, int width, int height, int radius,
            int tint, float light) {
        if (Ultra.enabled) {
            round(c, x, y, width, height, radius, Ultra.solid(tint, light));
            return;
        }
        // Считаем в настоящих пикселях экрана: кант получается тонким и чётким.
        int s = Math.max(1, (int) MinecraftClient.getInstance().getWindow().getScaleFactor());
        c.getMatrices().pushMatrix();
        c.getMatrices().scale(1f / s, 1f / s);
        x *= s;
        y *= s;
        width *= s;
        height *= s;
        int r = Math.max(2, Math.min(radius * s, Math.min(width, height) / 2));
        float k = Math.max(0f, Math.min(1f, light));
        if (Liquid.ready() && height >= 14 * s) {
            // Крупные окна непрозрачны, вложенные карточки ложатся поверх них полупрозрачно.
            float opacity = height > 60 * s || MinecraftClient.getInstance().currentScreen == null ? 1f : 0.6f;
            Liquid.draw(c, x, y, width, height, r, k, opacity * fade);
            round(c, x, y, width, height, r, (int) (8 + 46 * k) << 24 | tint & 0xFFFFFF);
            c.getMatrices().popMatrix();
            return;
        }
        round(c, x, y, width, height, r, (int) (48 + 40 * k) << 24 | 0xFFFFFF);
        round(c, x, y, width, height, r, (int) (10 + 36 * k) << 24 | tint & 0xFFFFFF);
        int bright = (int) (200 + 55 * k) << 24 | 0xFFFFFF;
        corners(c, RIM, x, y, width, height, r, faded(bright));
        int line = Math.max(1, s / 2);
        c.fill(x + r, y, x + width - r, y + line, faded((int) (130 + 60 * k) << 24 | 0xFFFFFF));
        c.fill(x + r, y + height - line, x + width - r, y + height, faded((int) (90 + 50 * k) << 24 | 0xFFFFFF));
        c.fill(x, y + r, x + line, y + height - r, faded(0x50FFFFFF));
        c.fill(x + width - line, y + r, x + width, y + height - r, faded(0x50FFFFFF));
        if (!Polish.lite() && width > r * 2 + 8 * s) {
            c.fill(x + r, y + line, x + width - r, y + line * 2, faded(0x30FF9AE0));
            c.fill(x + r, y + height - line * 2, x + width - r, y + height - line, faded(0x3070E8FF));
            double t = (System.currentTimeMillis() % 4_000 / 4_000.0 + x * 0.0007) % 1.0;
            int sheen = x + r + (int) (t * (width - r * 2 - 6 * s));
            for (int i = 0; i < 6; i++) {
                c.fill(sheen + i * s, y + line * 2, sheen + (i + 1) * s, y + height - line * 2,
                    faded((6 + 4 * Math.min(i, 5 - i)) << 24 | 0xFFFFFF));
            }
        }
        c.getMatrices().popMatrix();
    }

    /** Стекло для HUD: с тёмной подложкой, чтобы текст читался на светлом небе. */
    public static void panel(DrawContext c, int x, int y, int width, int height, int radius,
            int tint, float light) {
        if (Ultra.enabled) {
            round(c, x, y, width, height, radius, Ultra.solid(tint, light));
            return;
        }
        shadow(c, x, y, width, height, radius);
        round(c, x, y, width, height, radius, 0x70303A4A);
        glass(c, x, y, width, height, radius, tint, light);
        // Тонкий внутренний блик под верхней кромкой даёт ощущение толщины стекла.
        int r = Math.max(2, Math.min(radius, Math.min(width, height) / 2));
        if (width > r * 2 && !Polish.lite()) {
            c.fill(x + r, y + 1, x + width - r, y + 2, faded(0x38FFFFFF));
            c.fill(x + r, y + 2, x + width - r, y + 3, faded(0x14FFFFFF));
        }
    }

    /** Без сильного размытия стекло не похоже на стекло, поэтому поднимаем настройку игры. */
    public static void ensureBlur() {
        var option = MinecraftClient.getInstance().options.getMenuBackgroundBlurriness();
        if (!Ultra.enabled && option.getValue() < 8) {
            option.setValue(8);
        }
    }
}
