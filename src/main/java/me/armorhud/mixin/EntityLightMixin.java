package me.armorhud.mixin;

import me.armorhud.DynamicLight;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Динамический свет на мобах, предметах и руке: только значение lightmap, чанки не трогаются. */
@Mixin(EntityRenderer.class)
public class EntityLightMixin {
    @Inject(method = "getBlockLight", at = @At("RETURN"), cancellable = true)
    private void armorhud$dynamicLight(Entity entity, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        int level = DynamicLight.entityLight(entity);
        if (level > cir.getReturnValueI()) {
            cir.setReturnValue(level);
        }
    }
}
