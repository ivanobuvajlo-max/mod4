package me.armorhud.mixin;

import me.armorhud.SpawnBoost;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Пока рисуется броня дальнего игрока, GlintMixin отвечает «блика нет». Сама броня остаётся. */
@Mixin(ArmorFeatureRenderer.class)
public class SpawnArmorMixin {
    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
        at = @At("HEAD"))
    private void armorhud$glintStart(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
            BipedEntityRenderState state, float limbAngle, float limbDistance, CallbackInfo ci) {
        SpawnBoost.armorGlintOff = SpawnBoost.farPlayer(state);
    }

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
        at = @At("RETURN"))
    private void armorhud$glintEnd(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
            BipedEntityRenderState state, float limbAngle, float limbDistance, CallbackInfo ci) {
        SpawnBoost.armorGlintOff = false;
    }
}
