package me.armorhud.mixin;

import me.armorhud.RenderBoost;
import net.minecraft.client.render.WeatherRendering;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Дождь и снег не строятся и не рисуются. */
@Mixin(WeatherRendering.class)
public class WeatherMixin {
    @Inject(method = "buildPrecipitationPieces", at = @At("HEAD"), cancellable = true)
    private void armorhud$noBuild(CallbackInfo ci) {
        if (RenderBoost.particles()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderPrecipitation", at = @At("HEAD"), cancellable = true)
    private void armorhud$noRender(CallbackInfo ci) {
        if (RenderBoost.particles()) {
            ci.cancel();
        }
    }
}
