package me.armorhud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Список меток: переименовать или удалить. Esc — готово. */
public class MarksScreen extends Screen {
    public MarksScreen() {
        super(Text.literal("Метки"));
    }

    @Override
    protected void init() {
        int y = 36;
        for (Tracker.Mark mark : Tracker.marks()) {
            TextFieldWidget field = new TextFieldWidget(textRenderer, width / 2 - 100, y, 150, 18,
                Text.literal("Название"));
            field.setMaxLength(24);
            field.setText(mark.name);
            field.setChangedListener(text -> mark.name = text.isBlank() ? "Метка" : text.strip());
            addDrawableChild(field);
            addDrawableChild(ButtonWidget.builder(Text.literal("Удалить"), button -> {
                Tracker.remove(mark);
                clearAndInit();
            }).dimensions(width / 2 + 54, y - 1, 50, 20).build());
            y += 22;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        String title = Tracker.marks().isEmpty() ? "Меток пока нет: клавиша M ставит метку" : "Метки";
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 18, 0xFFFFFFFF);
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
