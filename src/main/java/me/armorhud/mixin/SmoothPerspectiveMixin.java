package me.armorhud.mixin;

import me.armorhud.Ambience;
import me.armorhud.render.AnimationEngine;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Плавный выезд камеры при F5. Расстояние только уменьшается, поэтому сквозь стены камера не проходит. */
@Mixin(Camera.class)
public class SmoothPerspectiveMixin {
    @Unique
    private long armorhud$start, armorhud$last;

    // clipToSpace вызывается только от третьего лица: пауза в вызовах означает новое переключение.
    @Inject(method = "clipToSpace(F)F", at = @At("RETURN"), cancellable = true, require = 1)
    private void armorhud$ease(float distance, CallbackInfoReturnable<Float> cir) {
        if (!Ambience.smoothView) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - armorhud$last > 120) {
            armorhud$start = now;
        }
        armorhud$last = now;
        float t = Math.min(1f, (now - armorhud$start) / 320f);
        if (t < 1f) {
            cir.setReturnValue(cir.getReturnValueF() * (0.2f + 0.8f * AnimationEngine.easeOutCubic(t)));
        }
    }
}
