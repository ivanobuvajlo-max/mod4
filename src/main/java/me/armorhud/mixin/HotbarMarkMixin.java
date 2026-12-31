package me.armorhud.mixin;

import me.armorhud.SlotMarks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class HotbarMarkMixin {
    @Inject(method = "renderHotbarItem(Lnet/minecraft/client/gui/DrawContext;IILnet/minecraft/client/render/RenderTickCounter;Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/item/ItemStack;I)V", at = @At("HEAD"), require = 1)
    private void armorhud$back(DrawContext context, int x, int y, RenderTickCounter counter, PlayerEntity player,
            ItemStack stack, int seed, CallbackInfo ci) {
        SlotMarks.back(context, stack, x, y);
    }

    @Inject(method = "renderHotbarItem(Lnet/minecraft/client/gui/DrawContext;IILnet/minecraft/client/render/RenderTickCounter;Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/item/ItemStack;I)V", at = @At("TAIL"), require = 1)
    private void armorhud$front(DrawContext context, int x, int y, RenderTickCounter counter, PlayerEntity player,
            ItemStack stack, int seed, CallbackInfo ci) {
        SlotMarks.front(context, stack, x, y);
    }
}
