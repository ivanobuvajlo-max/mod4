package me.armorhud.mixin;

import me.armorhud.Bloom;
import me.armorhud.Liquid;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.ObjectAllocator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class BloomMixin {
    @Shadow @Final private ObjectAllocator pool;

    @Inject(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/GameRenderer;renderWorld(Lnet/minecraft/client/render/RenderTickCounter;)V",
        shift = At.Shift.AFTER))
    private void armorhud$bloom(RenderTickCounter counter, boolean tick, CallbackInfo ci) {
        Bloom.render(pool);
        Liquid.capture();
    }
}
