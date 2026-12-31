package me.armorhud;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Окошко плеера поверх игры: мир не затемняется и не ставится на паузу. */
public class MiniPlayerScreen extends Screen {
    public MiniPlayerScreen() {
        super(Text.literal("Mini Player"));
    }

    private int left() {
        return (width - MiniPlayer.W) / 2;
    }

    private int top() {
        return height - MiniPlayer.H - 60;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        MiniPlayer.draw(c, left(), top(), mouseX, mouseY, true);
        super.render(c, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        return MiniPlayer.click(click.x(), click.y(), left(), top()) || super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_O) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
