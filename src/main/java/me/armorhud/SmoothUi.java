package me.armorhud;

import me.armorhud.render.AnimationEngine;
import net.minecraft.text.OrderedText;

/** Плавный чат, плавный Tab и общая прозрачность для ванильной отрисовки. */
public final class SmoothUi {
    public static boolean chat = true;
    public static boolean tab = true;

    /** Множитель прозрачности всего, что рисует DrawContext; 1 — не трогать. */
    public static float alpha = 1f;

    private static final int FRESH = 8;
    private static final OrderedText[] LINES = new OrderedText[FRESH];
    private static final long[] BORN = new long[FRESH];
    private static int next, added;
    private static float offset; // пиксели: сколько чату осталось доехать
    public static boolean collecting;

    /** Прогресс открытия Tab и был ли он нарисован игрой в этом кадре. */
    public static float tabShown;
    public static boolean tabDrawn;

    private SmoothUi() {
    }

    public static int fade(int argb) {
        return alpha >= 1f ? argb : (int) ((argb >>> 24) * alpha) << 24 | argb & 0xFFFFFF;
    }

    public static void messageStart() {
        collecting = true;
        added = 0;
    }

    public static void line(OrderedText text) {
        if (collecting) {
            LINES[next] = text;
            BORN[next] = System.currentTimeMillis();
            next = (next + 1) % FRESH;
            added++;
        }
    }

    public static void messageEnd(boolean atBottom, float lineHeight) {
        collecting = false;
        if (chat && atBottom) {
            slide(Math.min(added, 4) * lineHeight);
        }
    }

    public static void slide(float pixels) {
        offset = Math.max(-90f, Math.min(90f, offset + pixels));
    }

    /** Раз за отрисовку чата. */
    public static float chatOffset() {
        offset = chat ? AnimationEngine.smooth(offset, 0f, 14f, AnimationEngine.delta()) : 0f;
        return offset;
    }

    public static float lineOpacity(float opacity, OrderedText text) {
        if (!chat) {
            return opacity;
        }
        for (int i = 0; i < FRESH; i++) {
            if (LINES[i] == text) {
                float p = (System.currentTimeMillis() - BORN[i]) / 260f;
                return p >= 1f ? opacity : opacity * Math.max(0.05f, AnimationEngine.easeOutCubic(p));
            }
        }
        return opacity;
    }
}
