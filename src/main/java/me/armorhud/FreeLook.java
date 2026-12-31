package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.text.Text;

/** Свободный обзор: камера крутится вокруг игрока, а сам игрок смотрит туда же, куда смотрел. */
public class FreeLook {
    public static boolean enabled = false;
    public static boolean toggleMode = false;
    public static boolean active;
    public static float yaw, pitch;

    private static Perspective previous;
    private static boolean wasDown;

    /** На Hypixel изменение обзора запрещено правилами, поэтому там функция не включается. */
    private static boolean blocked(MinecraftClient client) {
        var server = client.getCurrentServerEntry();
        return server != null && server.address.toLowerCase().contains("hypixel");
    }

    static void tick(MinecraftClient client, KeyBinding key) {
        boolean down = key.isPressed();
        boolean pressed = down && !wasDown;
        wasDown = down;

        boolean want;
        if (toggleMode) {
            while (key.wasPressed()) {
                // нажатия уже учтены через pressed
            }
            want = pressed ? !active : active;
        } else {
            want = down;
        }
        want &= enabled && client.player != null && (active || client.currentScreen == null);

        if (want && blocked(client)) {
            want = false;
            if (pressed && client.player != null) {
                client.player.sendMessage(Text.literal("FreeLook is disabled on this server"), true);
            }
        }
        if (want && !active) {
            previous = client.options.getPerspective();
            yaw = client.player.getYaw();
            pitch = client.player.getPitch();
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            active = true;
        } else if (!want && active) {
            client.options.setPerspective(previous);
            active = false;
        }
    }

    /** Движение мыши уходит камере, а не игроку. */
    public static void turn(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
    }
}
