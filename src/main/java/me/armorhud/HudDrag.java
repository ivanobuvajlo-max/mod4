package me.armorhud;

import me.armorhud.render.AnimationEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Общая логика перетаскивания HUD для меню и отдельного редактора: рамки, прилипание, сброс. */
final class HudDrag {
    private static final HudGroup[] ALL = HudGroup.values(); // values() каждый раз копирует массив
    private static final int SNAP = 7, MARGIN = 4;

    private static HudGroup dragged;
    private static double grabX, grabY;
    private static float curX, curY;
    private static int goalX, goalY;
    private static int guideX = -1, guideY = -1;

    private HudDrag() {
    }

    private static boolean shown(HudGroup group, MinecraftClient client) {
        return switch (group) {
            case STATUS -> Config.version || Config.health || Config.fps && !Plate.enabled && !Watermark.enabled;
            case ARMOR -> Config.armor;
            case INFO -> !InfoPanel.lines(client).isEmpty();
            case EFFECTS -> Extras.effects;
            case KEYS -> Features.keystrokes;
            case PLATE -> Plate.enabled;
            case SESSION -> Session.enabled;
            case TARGET -> TargetCard.enabled;
            case COMPASS -> Polish.compass;
            case WATERMARK -> Watermark.enabled;
            case BARS -> GlassBars.enabled;
            case PLAYER -> Music.hudEnabled;
        };
    }

    private static boolean inside(double x, double y, int[] box) {
        return x >= box[0] && x < box[0] + box[2] && y >= box[1] && y < box[1] + box[3];
    }

    static boolean press(MinecraftClient client, double mx, double my, int width) {
        if (client.player == null) {
            return false;
        }
        for (int i = ALL.length - 1; i >= 0; i--) { // верхний слой выбирается первым
            if (!shown(ALL[i], client)) {
                continue;
            }
            int[] box = HudRenderer.bounds(ALL[i], client, width);
            if (inside(mx, my, box)) {
                dragged = ALL[i];
                grabX = mx - box[0];
                grabY = my - box[1];
                curX = goalX = box[0];
                curY = goalY = box[1];
                return true;
            }
        }
        return false;
    }

    static boolean drag(MinecraftClient client, double mx, double my, int width, int height) {
        if (dragged == null || client.player == null) {
            return false;
        }
        int[] box = HudRenderer.bounds(dragged, client, width);
        goalX = snap((int) Math.round(mx - grabX), box[2], width, true);
        goalY = snap((int) Math.round(my - grabY), box[3], height, false);
        return true;
    }

    /** Прилипание к краям и середине экрана; блок не выходит за экран. */
    private static int snap(int at, int size, int screen, boolean horizontal) {
        int guide = -1;
        int middle = (screen - size) / 2, far = screen - size - MARGIN;
        if (Math.abs(at - middle) <= SNAP) {
            at = middle;
            guide = screen / 2;
        } else if (at <= MARGIN + SNAP) {
            at = MARGIN;
            guide = MARGIN;
        } else if (at >= far - SNAP) {
            at = far;
            guide = screen - MARGIN - 1;
        }
        if (horizontal) {
            guideX = guide;
        } else {
            guideY = guide;
        }
        return Math.max(0, Math.min(Math.max(0, screen - size), at));
    }

    private static void place(MinecraftClient client, int x, int y, int width, int height) {
        int[] box = HudRenderer.bounds(dragged, client, width);
        if (dragged == HudGroup.PLAYER) {
            MiniPlayer.x = percent(x, width - box[2]);
            MiniPlayer.y = percent(y, height - box[3]);
        } else {
            dragged.dx += x - HudRenderer.rawX;
            dragged.dy += y - HudRenderer.rawY;
        }
    }

    private static int percent(int at, int room) {
        return room <= 0 ? 0 : Math.max(0, Math.min(100, Math.round(at * 100f / room)));
    }

    static void release(MinecraftClient client, int width, int height) {
        if (dragged == null) {
            return;
        }
        if (client.player != null) {
            place(client, goalX, goalY, width, height);
        }
        cancel();
        Config.save();
    }

    /** Колесо мыши над блоком меняет только его размер. */
    static boolean resize(MinecraftClient client, double mx, double my, int width, double amount) {
        if (client.player == null || dragged != null || amount == 0) {
            return false;
        }
        for (int i = ALL.length - 1; i >= 0; i--) {
            HudGroup group = ALL[i];
            if (shown(group, client) && inside(mx, my, HudRenderer.bounds(group, client, width))) {
                int step = amount > 0 ? 5 : -5;
                int next = Math.max(HudGroup.MIN_SCALE, Math.min(HudGroup.MAX_SCALE, percentOf(group) + step));
                if (group == HudGroup.PLAYER) {
                    Music.hudScale = next;
                } else {
                    group.scale = next;
                }
                Config.save();
                return true;
            }
        }
        return false;
    }

    private static int percentOf(HudGroup group) {
        return group == HudGroup.PLAYER ? Music.hudScale : group.scale;
    }

    static void cancel() {
        dragged = null;
        guideX = guideY = -1;
    }

    static boolean active() {
        return dragged != null;
    }

    static void reset() {
        cancel();
        for (HudGroup group : ALL) {
            group.dx = 0;
            group.dy = 0;
            group.scale = 100;
        }
        Music.hudScale = 100;
        MiniPlayer.x = MiniPlayer.DEFAULT_X;
        MiniPlayer.y = MiniPlayer.DEFAULT_Y;
        InventoryPanel.x = 100;
        InventoryPanel.y = 100;
        Config.save();
    }

    /** Двигает захваченный блок за мышью и рисует пунктирные рамки. */
    static void draw(DrawContext c, MinecraftClient client, int width, int height, int mouseX, int mouseY) {
        if (client.player == null) {
            return;
        }
        if (dragged != null) {
            float dt = AnimationEngine.delta();
            curX = AnimationEngine.smooth(curX, goalX, 28f, dt);
            curY = AnimationEngine.smooth(curY, goalY, 28f, dt);
            place(client, Math.round(curX), Math.round(curY), width, height);
            if (guideX >= 0) {
                c.fill(guideX, 0, guideX + 1, height, 0x60FFFFFF);
            }
            if (guideY >= 0) {
                c.fill(0, guideY, width, guideY + 1, 0x60FFFFFF);
            }
        }
        HudGroup hovered = null;
        for (HudGroup group : ALL) {
            if (!shown(group, client)) {
                continue;
            }
            int[] box = HudRenderer.bounds(group, client, width);
            if (group == HudGroup.PLAYER && (Music.current == null || client.currentScreen instanceof MenuScreen)) {
                c.getMatrices().pushMatrix();
                c.getMatrices().translate(box[0], box[1]);
                c.getMatrices().scale(Music.hudScale / 100f, Music.hudScale / 100f);
                MiniPlayer.draw(c, 0, 0, -1, -1, false);
                c.getMatrices().popMatrix();
            }
            boolean over = group == dragged || dragged == null && inside(mouseX, mouseY, box);
            if (over) {
                hovered = group;
            }
            dashed(c, box[0], box[1], box[2], box[3], over ? 0xFFFFFFFF : 0xB0000000 | Theme.rgb());
        }
        if (hovered != null) {
            String label = (Lang.russian ? hovered.labelRu : hovered.label) + "  " + percentOf(hovered) + "%";
            int w = Txt.width(Fonts.get(), label);
            int x = Math.max(2, Math.min(width - w - 4, mouseX + 8));
            int y = Math.min(height - 12, mouseY + 10);
            c.fill(x - 3, y - 3, x + w + 3, y + 11, 0xC0101218);
            Txt.draw(c, Fonts.of(c), label, x, y, 0xFFFFFFFF);
        }
    }

    private static void dashed(DrawContext c, int x, int y, int w, int h, int color) {
        for (int i = 0; i < w; i += 6) {
            int end = x + Math.min(w, i + 3);
            c.fill(x + i, y, end, y + 1, color);
            c.fill(x + i, y + h - 1, end, y + h, color);
        }
        for (int i = 0; i < h; i += 6) {
            int end = y + Math.min(h, i + 3);
            c.fill(x, y + i, x + 1, end, color);
            c.fill(x + w - 1, y + i, x + w, end, color);
        }
    }
}
