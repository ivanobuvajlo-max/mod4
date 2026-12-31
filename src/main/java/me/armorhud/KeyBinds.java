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
    private static KeyBinding freeLook;
    private static KeyBinding player;
    private static KeyBinding pause;
    private static KeyBinding reflect;
    private static KeyBinding spawn;
    private static int zoomBefore;
    private static Object seenWorld;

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

        freeLook = create("freelook", GLFW.GLFW_KEY_LEFT_ALT);
        player = create("player", GLFW.GLFW_KEY_O);
        pause = create("pause", GLFW.GLFW_KEY_I);
        reflect = create("reflect", GLFW.GLFW_KEY_V);

        spawn = create("spawn", GLFW.GLFW_KEY_UNKNOWN); // по умолчанию не назначена

        ClientTickEvents.END_CLIENT_TICK.register(KeyBinds::tick);
    }

    private static KeyBinding create(String name, int code) {
        KeyBinding binding = new KeyBinding("key.armorhud." + name, InputUtil.Type.KEYSYM, code, category);
        return KeyBindingHelper.registerKeyBinding(binding);
    }

    static boolean isMenuKey(net.minecraft.client.input.KeyInput input) {
        return menu != null && menu.matchesKey(input);
    }

    static String spawnKeyName() {
        return spawn == null || spawn.isUnbound() ? "—" : spawn.getBoundKeyLocalizedText().getString();
    }

    /** null снимает назначение. */
    static void bindSpawn(net.minecraft.client.input.KeyInput input) {
        spawn.setBoundKey(input == null ? InputUtil.UNKNOWN_KEY : InputUtil.fromKeyCode(input));
        KeyBinding.updateKeysByCode();
        MinecraftClient.getInstance().options.write();
    }

    /** Яркость того неба, что сейчас на экране. */
    private static int skyLight(int direction) {
        if (SunsetSky.active()) {
            SunsetSky.brightness = Math.max(20, Math.min(100, SunsetSky.brightness + direction * 10));
            return SunsetSky.brightness;
        }
        Sky.changeBrightness(direction * 0.1f);
        return Math.round(Sky.brightness * 100);
    }

    /** Вызывается каждый игровой тик. */
    private static void tick(MinecraftClient client) {
        if (client.world != seenWorld) { // смена мира или сервера, в том числе через прокси
            seenWorld = client.world;
            WorldCache.clear();
        }
        // Зум работает, пока клавиша зажата и не открыт никакой экран.
        boolean wasZooming = Extras.zooming;
        Extras.zooming = zoom.isPressed() && client.currentScreen == null;
        if (!wasZooming && Extras.zooming) {
            zoomBefore = Extras.zoomPower;
        } else if (wasZooming && !Extras.zooming && zoomBefore != Extras.zoomPower) {
            Config.save(); // сила зума изменилась колесом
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

        while (player.wasPressed()) {
            client.setScreen(new MiniPlayerScreen());
        }
        while (pause.wasPressed()) {
            Music.toggle();
        }
        FreeLook.tick(client, freeLook);

        Fullbright.tick(client);
        Music.tick();
        Sky.tick();

        Tracker.tick(client);
        HudExtras.tick(client);
        Alerts.tick(client);
        Movement.tick(client);
        CombatFocus.tick(client);
        TargetMarker.tick(client);
        JumpWave.tick(client);
        WorldScan.tick(client);
        Boost.tick(client);
        EntityBoost.tick(client);
        SpawnBoost.tick(client);
        WorldBoost.tick(client);
        Perf.tick(client);
        Cosmetics.tick(client);
        Trail.tick(client);
        TimeChanger.tick(client);
        HitColor.tick(client);
        DamageNumbers.tick(client);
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
                message = "Coordinates copied: " + coords;
            }
        }

        while (spawn.wasPressed()) {
            SpawnBoost.enabled = !SpawnBoost.enabled;
            SpawnBoost.tick(client); // действует сразу, не дожидаясь следующего тика
            message = Ultra.enabled ? "Оптимизация спавна включена режимом Ultra FPS"
                : "Оптимизация спавна: " + (SpawnBoost.enabled ? "ВКЛ" : "ВЫКЛ");
        }

        while (reflect.wasPressed()) {
            Reflections.mode = (Reflections.mode + 1) % Reflections.NAMES.length;
            message = Reflections.broken()
                ? "Отражения: шейдер не загрузился, смотрите logs/latest.log"
                : "Отражения: " + Reflections.NAMES[Reflections.mode];
        }
        while (nextSky.wasPressed()) {
            if (SunsetSky.active()) { // цвет неба под панорамой не виден — листаем панорамы
                SunsetSky.step(1);
                message = "Sky: " + Lang.tr(SunsetSky.name());
            } else {
                Sky.changePreset(1);
                message = "Sky: " + Lang.tr(Sky.NAMES[Sky.preset]);
            }
        }
        while (darker.wasPressed()) {
            message = "Sky brightness: " + skyLight(-1) + "%";
        }
        while (lighter.wasPressed()) {
            message = "Sky brightness: " + skyLight(1) + "%";
        }
        while (stars.wasPressed()) {
            // Дошли до 100% — начинаем снова с нуля.
            if (Sky.stars >= 0.99f) {
                Sky.stars = 0f;
            } else {
                Sky.changeStars(0.2f);
            }
            message = "Stars: " + Math.round(Sky.stars * 100) + "%";
        }

        if (message != null) {
            Config.save();
            if (client.player != null) {
                client.player.sendMessage(Text.literal(message), true);
            }
        }
    }
}
