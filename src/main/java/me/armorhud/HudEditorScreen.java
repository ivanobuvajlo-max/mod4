package me.armorhud;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Перетаскивание блоков HUD мышью без меню. R — сбросить, Esc — выйти. */
public class HudEditorScreen extends Screen {
    public HudEditorScreen() {
        super(Text.literal("HUD Layout"));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x40000010);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        HudDrag.draw(context, client, width, height, mouseX, mouseY);
        String hint = Lang.russian ? "Тяни блоки мышью, колесо — размер. R — сброс, Esc — готово"
            : "Drag to move, scroll to resize. R — reset, Esc — done";
        Txt.centered(context, Fonts.of(context), hint, width / 2, height / 2, 0xFFFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0 && HudDrag.press(client, click.x(), click.y(), width)) {
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        return HudDrag.drag(client, click.x(), click.y(), width, height)
            || super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        HudDrag.release(client, width, height);
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        return HudDrag.resize(client, mouseX, mouseY, width, verticalAmount)
            || super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_R) {
            HudDrag.reset();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void removed() {
        HudDrag.release(client, width, height);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
