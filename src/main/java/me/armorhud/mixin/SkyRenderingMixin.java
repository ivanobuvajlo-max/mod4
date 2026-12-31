package me.armorhud.mixin;

import me.armorhud.Sky;
import me.armorhud.SunsetSky;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void armorhud$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
        // Процедурное небо рисует всё само (купол, звёзды, туманности): ванильные звёзды и
        // закатное свечение выключаем, а цвет тумана берём у горизонта выбранного пресета.
        if (SunsetSky.active() && world.getRegistryKey() == World.OVERWORLD) {
            state.skyColor = SunsetSky.horizonColor();
            state.sunriseAndSunsetColor = 0;
            state.starBrightness = 0f;
            state.shouldRenderSkyDark = false;
        }
    }

    @Inject(method = "renderCelestialBodies", at = @At("TAIL"))
    private void armorhud$panorama(CallbackInfo ci) {
        SunsetSky.render();
    }
}
