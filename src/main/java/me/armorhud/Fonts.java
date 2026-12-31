package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.EffectGlyph;
import net.minecraft.client.font.GlyphProvider;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.util.Identifier;
import me.armorhud.mixin.TextRendererAccessor;

/**
 * Плавный шрифт (Inter) для меню и HUD мода. Ванильный интерфейс не меняется.
 *
 * Атлас глифов в игре фильтруется без сглаживания, поэтому один TTF на все масштабы даёт лесенки.
 * Здесь на каждый «размер в пикселях экрана» есть свой вариант (assets/armorhud/font/smooth_N.json),
 * и берётся тот, что ложится пиксель в пиксель под GUI Scale и текущий масштаб матрицы.
 */
public final class Fonts {
    private Fonts() {
    }

    public static boolean smooth = true;

    /** oversample * 100; список совпадает с набором json-файлов. */
    private static final int[] LEVELS = {100, 125, 150, 175, 200, 225, 250, 275, 300, 325, 350, 375, 400, 425, 450,
        475, 500, 525, 550, 575, 600, 625, 650, 675, 700, 725, 750, 775, 800, 900, 1000, 1100, 1200, 1400, 1600, 2000};
    private static final TextRenderer[] CACHE = new TextRenderer[LEVELS.length];

    private static float guiScale() {
        return (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
    }

    /** Для измерений и виджетов без масштабирования матрицы. */
    public static TextRenderer get() {
        return at(guiScale());
    }

    /** Для отрисовки: учитывает масштаб, уже наложенный на матрицу. */
    public static TextRenderer of(DrawContext c) {
        return at(guiScale() * Math.abs(c.getMatrices().m00()));
    }

    /** Ближайший к s локальный масштаб, при котором текст ложится точно в пиксели (не крупнее s). */
    static float snap(DrawContext c, float s) {
        if (!smooth) {
            return s;
        }
        float device = guiScale() * Math.abs(c.getMatrices().m00());
        if (device <= 0f) {
            return s;
        }
        float level = (float) Math.floor(device * s * 4f + 0.001f) / 4f;
        return Math.max(1f, level) / device;
    }

    private static TextRenderer at(float pixels) {
        if (!smooth) {
            return MinecraftClient.getInstance().textRenderer;
        }
        int wanted = Math.round(pixels * 100);
        int best = 0;
        for (int i = 1; i < LEVELS.length; i++) {
            if (Math.abs(LEVELS[i] - wanted) < Math.abs(LEVELS[best] - wanted)) {
                best = i;
            }
        }
        if (CACHE[best] == null) {
            CACHE[best] = create(LEVELS[best]);
        }
        return CACHE[best];
    }

    /** Копия игрового TextRenderer, где шрифт по умолчанию заменён на наш. */
    private static TextRenderer create(int level) {
        TextRenderer vanilla = MinecraftClient.getInstance().textRenderer;
        TextRenderer.GlyphsProvider base = ((TextRendererAccessor) vanilla).lumen$fonts();
        StyleSpriteSource font = new StyleSpriteSource.Font(Identifier.of("armorhud", "smooth_" + level));
        return new TextRenderer(new TextRenderer.GlyphsProvider() {
            @Override
            public GlyphProvider getGlyphs(StyleSpriteSource source) {
                return base.getGlyphs(StyleSpriteSource.DEFAULT.equals(source) ? font : source);
            }

            @Override
            public EffectGlyph getRectangleGlyph() {
                return base.getRectangleGlyph();
            }
        });
    }
}
