package me.armorhud.mixin;

import me.armorhud.MainMenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Наш фон в настройках, выборе мира и серверов. В игре (пауза) всё как обычно. */
@Mixin(Screen.class)
public class ScreenBackgroundMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void armorhud$background(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        if (MinecraftClient.getInstance().world == null && MainMenuScreen.enabled
                && !MainMenuScreen.useVanilla && !(screen instanceof TitleScreen)) {
            MainMenuScreen.backdrop(context, screen.width, screen.height);
            ci.cancel();
        }
    }
}
