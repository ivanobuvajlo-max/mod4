package me.armorhud.mixin;

import me.armorhud.Ambience;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Сила размытия меню растёт плавно; настройка игрока не меняется. */
@Mixin(GameOptions.class)
public class BlurFadeMixin {
    @Inject(method = "getMenuBackgroundBlurrinessValue", at = @At("RETURN"), cancellable = true)
    private void armorhud$fade(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Ambience.blur(cir.getReturnValueI()));
    }
}
