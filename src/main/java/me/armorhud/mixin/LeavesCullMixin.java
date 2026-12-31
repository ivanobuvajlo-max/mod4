package me.armorhud.mixin;

import me.armorhud.WorldBoost;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Грани между двумя блоками листвы не строятся. */
@Mixin(Block.class)
public class LeavesCullMixin {
    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
    private static void armorhud$leaves(BlockState state, BlockState otherState, Direction side,
            CallbackInfoReturnable<Boolean> cir) {
        if (WorldBoost.cullLeaves && state.getBlock() instanceof LeavesBlock
                && otherState.getBlock() instanceof LeavesBlock) {
            cir.setReturnValue(false);
        }
    }
}
