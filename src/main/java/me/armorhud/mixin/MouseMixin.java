package me.armorhud.mixin;

import me.armorhud.Extras;
import me.armorhud.Zoom;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void armorhud$zoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (Extras.zooming) {
            Zoom.scroll(vertical);
            ci.cancel(); // чтобы колесо не листало хотбар
        }
    }
}
