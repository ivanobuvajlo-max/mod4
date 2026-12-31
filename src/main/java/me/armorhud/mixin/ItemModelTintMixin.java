package me.armorhud.mixin;

import me.armorhud.EquipmentColorizer;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.HeldItemContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** После сборки слоёв модели предмета подменяет текстуры на перекрашенные. */
@Mixin(ItemModelManager.class)
public class ItemModelTintMixin {
    @Inject(method = "update(Lnet/minecraft/client/render/item/ItemRenderState;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/world/World;Lnet/minecraft/util/HeldItemContext;I)V",
        at = @At("TAIL"), require = 0)
    private void armorhud$tintItem(ItemRenderState state, ItemStack stack, ItemDisplayContext context,
            World world, HeldItemContext held, int seed, CallbackInfo ci) {
        EquipmentColorizer.applyItem(state, stack);
    }
}
