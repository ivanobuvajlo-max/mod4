package me.armorhud.mixin;

import me.armorhud.ToolAnim;
import me.armorhud.WeaponGlow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Вращение меча в руке от третьего лица (Разворот, Мельница и другие). */
@Mixin(HeldItemFeatureRenderer.class)
public class ThirdPersonItemMixin {
    @Inject(method = "renderItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/item/ItemRenderState;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;III)V"))
    private void armorhud$spin(ArmedEntityRenderState state, ItemRenderState itemState, ItemStack stack, Arm arm,
            MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (ToolAnim.thirdPerson && client.player != null && state instanceof PlayerEntityRenderState own
                && own.id == client.player.getId() && arm == state.mainArm && stack.isIn(ItemTags.SWORDS)) {
            ToolAnim.thirdPersonItem(matrices, ToolAnim.thirdPersonTime(state.handSwingProgress), arm == Arm.LEFT);
        }
        if (client.player != null && state instanceof PlayerEntityRenderState own
                && own.id == client.player.getId() && !own.invisible && !stack.isEmpty()) {
            WeaponGlow.thirdPerson(matrices, queue, stack, arm == Arm.LEFT);
        }
    }

    // В призрачном режиме плотную модель своего предмета не рисуем.
    @Redirect(method = "renderItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/item/ItemRenderState;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;III)V"))
    private void armorhud$ghost(ItemRenderState target, MatrixStack drawAt, OrderedRenderCommandQueue drawQueue,
            int drawLight, int overlay, int outline, ArmedEntityRenderState state, ItemRenderState itemState,
            ItemStack stack, Arm arm, MatrixStack matrices, OrderedRenderCommandQueue queue, int light) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && state instanceof PlayerEntityRenderState own
                && own.id == client.player.getId() && WeaponGlow.ghosted(stack)) {
            return;
        }
        target.render(drawAt, drawQueue, drawLight, overlay, outline);
    }
}
