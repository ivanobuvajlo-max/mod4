package me.armorhud.mixin;

import me.armorhud.DualBlur;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class DualBlurMixin {
    @Inject(method = "renderBlur", at = @At("HEAD"), cancellable = true)
    private void armorhud$dualBlur(CallbackInfo ci) {
        if (DualBlur.render()) {
            ci.cancel();
        }
    }
}
