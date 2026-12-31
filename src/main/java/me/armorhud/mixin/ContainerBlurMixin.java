package me.armorhud.mixin;

import me.armorhud.Ambience;
import me.armorhud.Ultra;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Инвентарь и сундуки: размываем всё, что нарисовано до экрана. */
@Mixin(Screen.class)
public class ContainerBlurMixin {
    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void armorhud$blur(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (Ambience.screenBlur && !Ultra.enabled && (Object) this instanceof HandledScreen<?>
                && MinecraftClient.getInstance().world != null) {
            context.applyBlur();
        }
    }
}
