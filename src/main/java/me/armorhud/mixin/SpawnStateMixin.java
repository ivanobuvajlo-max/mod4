package me.armorhud.mixin;

import me.armorhud.SpawnBoost;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Правит готовое состояние игрока: тень, 2-й слой скина, плащ и ник. */
@Mixin(EntityRenderer.class)
public class SpawnStateMixin {
    /** Тень не только не рисуется, но и не считается по блокам под ногами. */
    @Inject(method = "updateShadow(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/entity/state/EntityRenderState;)V",
        at = @At("HEAD"), cancellable = true)
    private void armorhud$noShadow(Entity entity, EntityRenderState state, CallbackInfo ci) {
        if (entity instanceof PlayerEntity && SpawnBoost.on()) {
            state.shadowRadius = 0f;
            state.shadowPieces.clear();
            ci.cancel();
        }
    }

    /** Вызывается после всех updateRenderState, поэтому значения уже не перезапишутся. */
    @Inject(method = "getAndUpdateRenderState(Lnet/minecraft/entity/Entity;F)Lnet/minecraft/client/render/entity/state/EntityRenderState;",
        at = @At("RETURN"))
    private void armorhud$light(Entity entity, float delta, CallbackInfoReturnable<EntityRenderState> cir) {
        if (!(cir.getReturnValue() instanceof PlayerEntityRenderState state) || !SpawnBoost.on()
                || entity == MinecraftClient.getInstance().player) {
            return;
        }
        if (SpawnBoost.hideName(state.squaredDistanceToCamera)) {
            state.displayName = null;
            state.playerName = null; // строка счёта под ником
        }
        if (SpawnBoost.farPlayer(state)) {
            state.capeVisible = false; // его проверяет CapeFeatureRenderer
            state.hatVisible = false;
            state.jacketVisible = false;
            state.leftSleeveVisible = false;
            state.rightSleeveVisible = false;
            state.leftPantsLegVisible = false;
            state.rightPantsLegVisible = false;
        }
    }
}
