package me.armorhud.mixin;

import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Игра падает при втором размытии за кадр, поэтому повторный вызов пропускается. */
@Mixin(DrawContext.class)
public class BlurOnceMixin {
    @Unique
    private boolean armorhud$blurred;

    @Inject(method = "applyBlur", at = @At("HEAD"), cancellable = true)
    private void armorhud$once(CallbackInfo ci) {
        if (armorhud$blurred) {
            ci.cancel();
        }
        armorhud$blurred = true;
    }
}
