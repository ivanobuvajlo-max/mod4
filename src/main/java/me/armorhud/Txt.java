package me.armorhud;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Текст HUD и списков: кэш ширин и обрезанных строк, в Ultra FPS — без тени.
 * Кэш живёт 2 секунды, поэтому смена ресурспака или F3+T не оставит старых ширин.
 */
final class Txt {
    private static final long LIFE = 2_000;
    private static final int LIMIT = 512;

    private static final class Cache {
        final Map<String, Integer> widths = new HashMap<>();
        final Map<String, Trim> trims = new HashMap<>();
    }

    private record Trim(int max, String text) {}

    private static final Map<TextRenderer, Cache> CACHES = new IdentityHashMap<>();
    private static long clearedAt;

    private Txt() {
    }

    private static Cache cache(TextRenderer font) {
        long now = System.currentTimeMillis();
        if (now - clearedAt > LIFE) {
            clearedAt = now;
            CACHES.clear();
        }
        Cache cache = CACHES.computeIfAbsent(font, f -> new Cache());
        if (cache.widths.size() > LIMIT) {
            cache.widths.clear();
        }
        if (cache.trims.size() > LIMIT) {
            cache.trims.clear();
        }
        return cache;
    }

    static int width(TextRenderer font, String text) {
        Map<String, Integer> widths = cache(font).widths;
        Integer known = widths.get(text);
        if (known == null) {
            known = font.getWidth(text);
            widths.put(text, known);
        }
        return known;
    }

    static String trim(TextRenderer font, String text, int max) {
        Map<String, Trim> trims = cache(font).trims;
        Trim known = trims.get(text);
        if (known == null || known.max() != max) {
            known = new Trim(max, font.trimToWidth(text, max));
            trims.put(text, known);
        }
        return known.text();
    }

    static void draw(DrawContext c, TextRenderer font, String text, int x, int y, int color) {
        color = Ui.faded(color);
        if (Ui.fade < 1f && color >>> 24 < 8) {
            return; // почти прозрачный текст игра может нарисовать непрозрачным
        }
        c.drawText(font, text, x, y, color, !Ultra.enabled);
    }

    static void centered(DrawContext c, TextRenderer font, String text, int centerX, int y, int color) {
        draw(c, font, text, centerX - width(font, text) / 2, y, color);
    }

    static void clear() {
        CACHES.clear();
    }
}
