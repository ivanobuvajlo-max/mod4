package me.armorhud.mixin;

import me.armorhud.RenderBoost;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Без бликов зачарований предмет и броня рисуются за один проход. */
@Mixin(ItemStack.class)
public class GlintMixin {
    @Inject(method = "hasGlint", at = @At("HEAD"), cancellable = true)
    private void armorhud$noGlint(CallbackInfoReturnable<Boolean> cir) {
        if (RenderBoost.glintOff() || me.armorhud.SpawnBoost.armorGlintOff) {
            cir.setReturnValue(false);
        }
    }
}
