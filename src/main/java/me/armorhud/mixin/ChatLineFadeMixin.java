package me.armorhud.mixin;

import me.armorhud.SmoothUi;
import net.minecraft.text.OrderedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Fade-in только что пришедших строк чата. */
@Mixin(targets = "net.minecraft.client.gui.hud.ChatHud$Hud")
public class ChatLineFadeMixin {
    @ModifyVariable(method = "text", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float armorhud$fade(float opacity, int y, float original, OrderedText text) {
        return SmoothUi.lineOpacity(opacity, text);
    }
}
