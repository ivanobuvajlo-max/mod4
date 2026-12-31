package me.armorhud.mixin;

import me.armorhud.SpawnBoost;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.ElytraFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Элитры дальних игроков не рисуются. */
@Mixin(ElytraFeatureRenderer.class)
public class SpawnElytraMixin {
    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
        at = @At("HEAD"), cancellable = true)
    private void armorhud$noElytra(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
            BipedEntityRenderState state, float limbAngle, float limbDistance, CallbackInfo ci) {
        if (SpawnBoost.farPlayer(state)) {
            ci.cancel();
        }
    }
}
