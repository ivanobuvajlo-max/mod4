package me.armorhud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Список друзей для PlayerGlow: ники через запятую. Esc — сохранить. */
public class FriendsScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget field;

    public FriendsScreen(Screen parent) {
        super(Text.literal("Glow Friends"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        field = new TextFieldWidget(Fonts.get(), width / 2 - 120, height / 2 - 10, 240, 20,
            Text.literal("Friends"));
        field.setMaxLength(512);
        field.setText(PlayerGlow.friends);
        field.setPlaceholder(Text.literal("Nick1, Nick2, Nick3"));
        field.setChangedListener(text -> PlayerGlow.friends = text);
        addDrawableChild(field);
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, 0x60000010);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        int x = width / 2 - 132, y = height / 2 - 34;
        Ui.shadow(c, x, y, 264, 78, 12);
        Ui.round(c, x, y, 264, 78, 12, 0x70303C4E);
        Ui.glass(c, x, y, 264, 78, 12, Theme.rgb(), 0.25f);
        c.drawCenteredTextWithShadow(Fonts.of(c), "Glow Friends", width / 2, y + 8, 0xFFFFFFFF);
        c.drawCenteredTextWithShadow(Fonts.of(c), "Comma-separated nicknames. Esc to save.",
            width / 2, y + 58, 0xFFC8D4E4);
        super.render(c, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
