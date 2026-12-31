package me.armorhud.mixin;

import me.armorhud.RenderBoost;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Дальние и оставшиеся за спиной блок-сущности не рисуются. */
@Mixin(BlockEntityRenderManager.class)
public class BlockEntityCullMixin {
    @Inject(method = "getRenderState", at = @At("HEAD"), cancellable = true)
    private void armorhud$cull(BlockEntity blockEntity, float tickProgress,
            ModelCommandRenderer.CrumblingOverlayCommand crumbling,
            CallbackInfoReturnable<BlockEntityRenderState> cir) {
        if (RenderBoost.skip(blockEntity)) {
            cir.setReturnValue(null);
        }
    }
}
