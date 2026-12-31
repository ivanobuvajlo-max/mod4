package me.armorhud.mixin;

import me.armorhud.Bloom;
import me.armorhud.Liquid;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class BloomMixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void armorhud$frame(RenderTickCounter counter, boolean tick, CallbackInfo ci) {
        me.armorhud.render.AnimationEngine.frame();
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/GameRenderer;renderWorld(Lnet/minecraft/client/render/RenderTickCounter;)V",
        shift = At.Shift.AFTER), require = 0)
    private void armorhud$bloom(RenderTickCounter counter, boolean tick, CallbackInfo ci) {
        Bloom.render();
        me.armorhud.Ambience.render();
        me.armorhud.MotionBlur.render();
        Liquid.capture();
        me.armorhud.PostPool.endFrame();
    }

    // До очистки глубины под руку: отражениям нужна глубина мира.
    @Inject(method = "renderWorld", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/WorldRenderer;render", shift = At.Shift.AFTER), require = 0)
    private void armorhud$afterWorld(RenderTickCounter counter, CallbackInfo ci) {
        me.armorhud.Reflections.render();
        me.armorhud.EffectBloom.composite(); // порядок важен: свечение поверх отражений
    }

    // Свечение эффектов складывается с миром до отрисовки руки.
}
