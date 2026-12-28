package me.armorhud.mixin;

import me.armorhud.Sky;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void armorhud$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (me.armorhud.SunsetSky.active() && world.getRegistryKey() == net.minecraft.world.World.OVERWORLD) {
            state.skyColor = me.armorhud.SunsetSky.BASE[me.armorhud.SunsetSky.kind];
            state.sunriseAndSunsetColor = 0;
            state.shouldRenderSkyDark = false;
            return;
        }
        if (Sky.preset == 0) return;
        float k = me.armorhud.SunsetSky.shimmer
            ? 0.12f + 0.12f * (float) Math.sin(System.currentTimeMillis() % 120_000 / 120_000.0 * Math.PI * 2) : 0f;
        state.skyColor = net.minecraft.util.math.ColorHelper.lerp(k,
            Sky.shade(Sky.SKY[Sky.preset]), Sky.shade(Sky.GLOW[Sky.preset]));
        state.sunriseAndSunsetColor = 0xB0000000 | (Sky.shade(Sky.GLOW[Sky.preset]) & 0xFFFFFF);
        state.starBrightness = Sky.stars;
        state.shouldRenderSkyDark = false;
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "renderCelestialBodies", at = @org.spongepowered.asm.mixin.injection.At("TAIL"))
    private void armorhud$panorama(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        me.armorhud.SunsetSky.render();
    }
}
