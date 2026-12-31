package me.armorhud.mixin;

import me.armorhud.SpawnBoost;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Прозрачная подложка только для надписей из SpawnLabelMixin; настройка игрока не меняется. */
@Mixin(GameOptions.class)
public class SpawnLabelBackgroundMixin {
    @Inject(method = "getTextBackgroundOpacity(F)F", at = @At("HEAD"), cancellable = true)
    private void armorhud$noPlate(float fallback, CallbackInfoReturnable<Float> cir) {
        if (SpawnBoost.drawingLabel) {
            cir.setReturnValue(0f);
        }
    }
}
