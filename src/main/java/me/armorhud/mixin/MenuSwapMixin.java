package me.armorhud.mixin;

import me.armorhud.MainMenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Ванильный TitleScreen подменяется до показа, поэтому не мелькает ни на кадр. */
@Mixin(MinecraftClient.class)
public class MenuSwapMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen armorhud$swap(Screen screen) {
        boolean title = screen instanceof TitleScreen
            || screen == null && ((MinecraftClient) (Object) this).world == null;
        return title && MainMenuScreen.enabled && !MainMenuScreen.useVanilla ? new MainMenuScreen() : screen;
    }
}
