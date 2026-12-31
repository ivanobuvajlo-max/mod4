package me.armorhud.mixin;

import me.armorhud.PlayerGlow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Отдаёт игроку цвет контура: игра сама рисует его силуэт с бронёй и предметами. */
@Mixin(EntityRenderer.class)
public class OutlineStateMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/entity/state/EntityRenderState;F)V",
        at = @At("TAIL"))
    private void armorhud$outline(Entity entity, EntityRenderState state, float delta, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (PlayerGlow.mode != 0 && client.world != null && entity instanceof PlayerEntity player) {
            int color = PlayerGlow.outline(client, player);
            if (color != 0) {
                state.outlineColor = color;
            }
        }
    }
}
