package me.armorhud.mixin;

import me.armorhud.Skins;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Растягивает модель только своего игрока (на картинку, хитбокс не меняется). */
@Mixin(PlayerEntityRenderer.class)
public class PlayerShapeMixin {
    @Inject(method = "scale(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;)V",
        at = @At("TAIL"))
    private void armorhud$shape(PlayerEntityRenderState state, MatrixStack matrices, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (Skins.shape > 0 && client.player != null && state.id == client.player.getId()) {
            matrices.scale(Skins.scale(0), Skins.scale(1), Skins.scale(2));
        }
    }
}
