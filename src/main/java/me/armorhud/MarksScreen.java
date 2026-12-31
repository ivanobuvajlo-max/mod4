package me.armorhud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Список меток: переименовать или удалить. Esc — готово. */
public class MarksScreen extends Screen {
    public MarksScreen() {
        super(Text.literal("Marks"));
    }

    @Override
    protected void init() {
        int y = 36;
        for (Tracker.Mark mark : Tracker.marks()) {
            TextFieldWidget field = new TextFieldWidget(Fonts.get(), width / 2 - 100, y, 150, 18,
                Text.literal("Name"));
            field.setMaxLength(24);
            field.setText(mark.name);
            field.setChangedListener(text -> mark.name = text.isBlank() ? "Mark" : text.strip());
            addDrawableChild(field);
            addDrawableChild(ButtonWidget.builder(Text.literal("Delete"), button -> {
                Tracker.remove(mark);
                clearAndInit();
            }).dimensions(width / 2 + 54, y - 1, 50, 20).build());
            y += 22;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        String title = Tracker.marks().isEmpty() ? "No marks yet: press M to place one" : "Marks";
        context.drawCenteredTextWithShadow(Fonts.of(context), title, width / 2, 18, 0xFFFFFFFF);
    }

    @Override
    public void removed() {
        Tracker.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
