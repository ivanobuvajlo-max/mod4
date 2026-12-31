package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * UiSounds: мягкие стеклянные клики по кнопкам и плавный звук открытия/закрытия
 * меню LiquidGlass. Громкость настраивается во вкладке Settings.
 */
public class UiSounds {
    public static boolean enabled = true;
    public static int volume = 50; // %

    public static void click() {
        play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.9f, 0.45f);
    }

    public static void open() {
        play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 0.5f);
    }

    public static void close() {
        play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.75f, 0.45f);
    }

    private static void play(SoundEvent sound, float pitch, float gain) {
        if (!enabled) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        client.getSoundManager().play(PositionedSoundInstance.master(sound, pitch, volume / 100f * gain));
    }
}
