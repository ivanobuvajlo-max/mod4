package me.armorhud;

import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Профили: два встроенных пресета и свои сборки под своими именами. Всё в один щелчок. */
public class ProfilesScreen extends Screen {
    private static final int W = 240, ROW = 18;
    private final Screen parent;
    private TextFieldWidget field;
    private List<String> names = List.of();
    private int scroll;
    private float scrollShown; // в строках, плавно догоняет scroll
    private String status = "";

    public ProfilesScreen(Screen parent) {
        super(Text.literal("Profiles"));
        this.parent = parent;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return Math.max(6, (height - boxHeight()) / 2);
    }

    private int rows() {
        return Math.max(2, Math.min(7, (height - 110) / ROW));
    }

    private int boxHeight() {
        return 92 + rows() * ROW;
    }

    @Override
    protected void init() {
        String old = field == null ? "" : field.getText();
        field = new TextFieldWidget(Fonts.get(), left() + 8, top() + 46, W - 80, 16, Text.literal("Name"));
        field.setMaxLength(32);
        field.setText(old);
        field.setPlaceholder(Text.literal(Lang.russian ? "Название сборки" : "Profile name"));
        addDrawableChild(field);
        names = Profiles.names();
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, 0x60000010);
    }

    private void button(DrawContext c, int x, int y, int w, String label, int mouseX, int mouseY) {
        boolean hover = MenuScreen.inside(mouseX, mouseY, x, y, w, 16);
        Ui.round(c, x, y, w, 16, 6, hover ? 0xC0000000 | Theme.rgb() : 0x40FFFFFF);
        Txt.centered(c, Fonts.of(c), label, x + w / 2, y + 4, 0xFFFFFFFF);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        int x = left(), y = top(), h = boxHeight();
        boolean ru = Lang.russian;
        Ui.shadow(c, x, y, W, h, 12);
        Ui.round(c, x, y, W, h, 12, 0xE0141822);
        Txt.centered(c, Fonts.of(c), ru ? "Профили" : "Profiles", width / 2, y + 8, 0xFFFFFFFF);
        button(c, x + 8, y + 22, 110, ru ? "PvP / Дуэли" : "PvP / Duels", mouseX, mouseY);
        button(c, x + 122, y + 22, 110, ru ? "Эстетик / Красота" : "Aesthetic", mouseX, mouseY);
        button(c, x + W - 68, y + 46, 60, ru ? "Сохранить" : "Save", mouseX, mouseY);
        scrollShown = me.armorhud.render.AnimationEngine.smooth(scrollShown, scroll, 14f,
            me.armorhud.render.AnimationEngine.delta());
        c.enableScissor(x, y + 68, x + W, y + 68 + rows() * ROW);
        int first = (int) scrollShown, shift = Math.round((scrollShown - first) * ROW);
        for (int i = 0; i <= rows() && i + first < names.size(); i++) {
            int ry = y + 68 + i * ROW - shift;
            button(c, x + 8, ry, W - 36, names.get(i + first), mouseX, mouseY);
            button(c, x + W - 24, ry, 16, "x", mouseX, mouseY);
        }
        c.disableScissor();
        if (names.isEmpty()) {
            Txt.centered(c, Fonts.of(c), ru ? "Своих сборок пока нет" : "No saved profiles yet", width / 2, y + 74, 0xFFA8B4C8);
        }
        Txt.centered(c, Fonts.of(c), status.isEmpty() ? (ru ? "Esc — назад" : "Esc — back") : status,
            width / 2, y + h - 14, 0xFFC8D4E4);
        super.render(c, mouseX, mouseY, delta);
    }

    private void save() {
        String name = Profiles.clean(field.getText());
        if (name.isEmpty()) {
            status = Lang.russian ? "Введите название" : "Type a name";
            return;
        }
        status = Profiles.save(name) ? (Lang.russian ? "Сохранено: " : "Saved: ") + name
            : Lang.russian ? "Не удалось сохранить" : "Save failed";
        names = Profiles.names();
    }

    private void preset(int number) {
        Presets.apply(number);
        Config.save();
        status = (Lang.russian ? "Применено: " : "Applied: ") + Presets.NAMES[number];
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = left(), y = top();
        if (click.button() == 0) {
            if (MenuScreen.inside(mx, my, x + 8, y + 22, 110, 16)) {
                preset(0);
                return true;
            }
            if (MenuScreen.inside(mx, my, x + 122, y + 22, 110, 16)) {
                preset(1);
                return true;
            }
            if (MenuScreen.inside(mx, my, x + W - 68, y + 46, 60, 16)) {
                save();
                return true;
            }
            int first = (int) scrollShown, shift = Math.round((scrollShown - first) * ROW);
            boolean inList = my >= y + 68 && my < y + 68 + rows() * ROW;
            for (int i = 0; inList && i <= rows() && i + first < names.size(); i++) {
                int ry = y + 68 + i * ROW - shift;
                String name = names.get(i + first);
                if (MenuScreen.inside(mx, my, x + 8, ry, W - 36, 16)) {
                    status = Profiles.load(name) ? (Lang.russian ? "Загружено: " : "Loaded: ") + name
                        : Lang.russian ? "Не удалось загрузить" : "Load failed";
                    return true;
                }
                if (MenuScreen.inside(mx, my, x + W - 24, ry, 16, 16)) {
                    Profiles.delete(name);
                    names = Profiles.names();
                    scroll = Math.max(0, Math.min(scroll, names.size() - rows()));
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(Math.max(0, names.size() - rows()), scroll - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ENTER) {
            save();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
