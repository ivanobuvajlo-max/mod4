package me.armorhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Все клавиши мода и их обработка. */
public class KeyBinds {
    private static KeyBinding.Category category;

    private static KeyBinding menu;
    private static KeyBinding zoom;
    private static KeyBinding nextSky;
    private static KeyBinding darker;
    private static KeyBinding lighter;
    private static KeyBinding stars;
    private static KeyBinding copy;
    private static KeyBinding mark;
    private static KeyBinding marks;

    public static void register() {
        category = KeyBinding.Category.create(Identifier.of("armorhud", "main"));

        menu = create("menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        zoom = create("zoom", GLFW.GLFW_KEY_C);
        nextSky = create("sky", GLFW.GLFW_KEY_J);
        darker = create("darker", GLFW.GLFW_KEY_LEFT_BRACKET);
        lighter = create("lighter", GLFW.GLFW_KEY_RIGHT_BRACKET);
        stars = create("stars", GLFW.GLFW_KEY_N);

        copy = create("copy", GLFW.GLFW_KEY_K);

        mark = create("mark", GLFW.GLFW_KEY_M);
        marks = create("marks", GLFW.GLFW_KEY_APOSTROPHE);

        ClientTickEvents.END_CLIENT_TICK.register(KeyBinds::tick);
    }

    private static KeyBinding create(String name, int code) {
        KeyBinding binding = new KeyBinding("key.armorhud." + name, InputUtil.Type.KEYSYM, code, category);
        return KeyBindingHelper.registerKeyBinding(binding);
    }

    /** Вызывается каждый игровой тик. */
    private static void tick(MinecraftClient client) {
        // Зум работает, пока клавиша зажата и не открыт никакой экран.
        boolean wasZooming = Extras.zooming;
        Extras.zooming = zoom.isPressed() && client.currentScreen == null;
        if (wasZooming && !Extras.zooming) {
            Config.save(); // сила зума могла измениться колесом
        }

        // Заменяем стандартный титульный экран своим.
        if (MainMenuScreen.enabled && !MainMenuScreen.useVanilla && client.getOverlay() == null
                && client.currentScreen instanceof TitleScreen) {
            client.setScreen(new MainMenuScreen());
        }

        while (menu.wasPressed()) {
            client.setScreen(new MenuScreen());
        }

        while (marks.wasPressed()) {
            if (client.world != null) {
                client.setScreen(new MarksScreen());
            }
        }

        Fog.spawnDust(client);
        Fullbright.tick(client);
        Music.tick();

        Tracker.tick(client);
        HudExtras.tick(client);
        Movement.tick(client);
        JumpWave.tick(client);
        Lines.tick(client);
        Boost.tick(client);
        Cosmetics.tick(client);
        Trail.tick(client);
        Polish.tick(client.getCurrentFps());
        Session.tick(client);

        String message = null;

        while (mark.wasPressed()) {
            if (client.player != null && client.world != null) {
                message = Tracker.mark(client);
            }
        }
        while (copy.wasPressed()) {
            if (client.player != null) {
                String coords = client.player.getBlockX() + " " + client.player.getBlockY()
                    + " " + client.player.getBlockZ();
                client.keyboard.setClipboard(coords);
                message = "Координаты скопированы: " + coords;
            }
        }

        while (nextSky.wasPressed()) {
            Sky.changePreset(1);
            message = "Небо: " + Sky.NAMES[Sky.preset];
        }
        while (darker.wasPressed()) {
            Sky.changeBrightness(-0.1f);
            message = "Яркость неба: " + Math.round(Sky.brightness * 100) + "%";
        }
        while (lighter.wasPressed()) {
            Sky.changeBrightness(0.1f);
            message = "Яркость неба: " + Math.round(Sky.brightness * 100) + "%";
        }
        while (stars.wasPressed()) {
            // Дошли до 100% — начинаем снова с нуля.
            if (Sky.stars >= 0.99f) {
                Sky.stars = 0f;
            } else {
                Sky.changeStars(0.2f);
            }
            message = "Звёзды: " + Math.round(Sky.stars * 100) + "%";
        }

        if (message != null) {
            Config.save();
            if (client.player != null) {
                client.player.sendMessage(Text.literal(message), true);
            }
        }
    }
}
