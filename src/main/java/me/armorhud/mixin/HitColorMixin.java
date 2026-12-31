package me.armorhud.mixin;

import me.armorhud.HitColor;
import me.armorhud.HitColorState;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** HitColor: запоминает остаток вспышки и выбирает нужную ступень оверлея. */
@Mixin(LivingEntityRenderer.class)
public class HitColorMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void armorhud$capture(LivingEntity entity, LivingEntityRenderState state, float tickProgress, CallbackInfo ci) {
        if (!HitColor.enabled) {
            return;
        }
        float left = entity.deathTime > 0 ? 1f
            : entity.maxHurtTime > 0 ? (entity.hurtTime - tickProgress) / entity.maxHurtTime : 0f;
        ((HitColorState) state).armorhud$hitLevel(HitColor.level(left));
    }

    @Inject(method = "getOverlay", at = @At("HEAD"), cancellable = true)
    private static void armorhud$overlay(LivingEntityRenderState state, float whiteProgress,
            CallbackInfoReturnable<Integer> cir) {
        if (HitColor.enabled && state.hurt) {
            cir.setReturnValue(OverlayTexture.packUv(OverlayTexture.getU(whiteProgress),
                ((HitColorState) state).armorhud$hitLevel()));
        }
    }
}
