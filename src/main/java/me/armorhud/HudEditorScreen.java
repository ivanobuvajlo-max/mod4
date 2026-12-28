package me.armorhud;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Перетаскивание блоков HUD мышью. R — сбросить, Esc — выйти. */
public class HudEditorScreen extends Screen {
    private HudGroup dragged;
    private double grabX;
    private double grabY;

    public HudEditorScreen() {
        super(Text.literal("Положение HUD"));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x40000010);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        for (HudGroup group : HudGroup.values()) {
            if (!shown(group)) {
                continue;
            }
            int[] box = HudRenderer.bounds(group, client, width);
            int color = group == dragged ? 0xFFFF4DA6 : Theme.accent();

            context.fill(box[0], box[1], box[0] + box[2], box[1] + 1, color);
            context.fill(box[0], box[1] + box[3] - 1, box[0] + box[2], box[1] + box[3], color);
            context.fill(box[0], box[1], box[0] + 1, box[1] + box[3], color);
            context.fill(box[0] + box[2] - 1, box[1], box[0] + box[2], box[1] + box[3], color);

            if (inside(mouseX, mouseY, box)) {
                context.drawTextWithShadow(textRenderer, group.label, mouseX + 8, mouseY + 8, 0xFFFFFFFF);
            }
        }
        context.drawCenteredTextWithShadow(textRenderer, "Тяните блоки мышью. R — сброс, Esc — готово",
            width / 2, height / 2, 0xFFFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    /** Выключенные плашка и компас не должны перехватывать мышь друг у друга. */
    private static boolean shown(HudGroup group) {
        return (group != HudGroup.PLATE || Plate.enabled) && (group != HudGroup.COMPASS || Polish.compass);
    }

    private static boolean inside(double x, double y, int[] box) {
        return x >= box[0] && x < box[0] + box[2] && y >= box[1] && y < box[1] + box[3];
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (HudGroup group : HudGroup.values()) {
            int[] box = HudRenderer.bounds(group, client, width);
            if (shown(group) && inside(click.x(), click.y(), box)) {
                dragged = group;
                grabX = click.x() - box[0];
                grabY = click.y() - box[1];
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragged == null) {
            return super.mouseDragged(click, offsetX, offsetY);
        }
        int[] box = HudRenderer.bounds(dragged, client, width);
        // Не даём блоку уехать за край экрана.
        int x = (int) Math.max(0, Math.min(width - box[2], click.x() - grabX));
        int y = (int) Math.max(0, Math.min(height - box[3], click.y() - grabY));
        dragged.dx += x - box[0];
        dragged.dy += y - box[1];
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragged = null;
        Config.save();
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_R) {
            for (HudGroup group : HudGroup.values()) {
                group.dx = 0;
                group.dy = 0;
            }
            Config.save();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
