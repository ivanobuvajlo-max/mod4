package me.armorhud.mixin;

import me.armorhud.EntityBoost;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Отсечение за камерой уже делает сама игра; здесь добавлены дальность и лимит толпы. */
@Mixin(EntityRenderManager.class)
public class EntityCullMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void armorhud$cull(Entity entity, Frustum frustum, double x, double y, double z,
            CallbackInfoReturnable<Boolean> cir) {
        if (EntityBoost.skip(entity, x, y, z) || me.armorhud.SpawnBoost.skip(entity, x, y, z)
                || me.armorhud.RenderBoost.skipFrame(entity, x, y, z)) {
            cir.setReturnValue(false);
        }
    }
}
