package me.armorhud.mixin;

import me.armorhud.Features;
import me.armorhud.HandGlow;
import me.armorhud.Models;
import me.armorhud.Sword;
import me.armorhud.ToolAnim;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    // Срабатывает прямо перед отрисовкой предмета, поэтому поворот идёт вокруг самого меча.
    @Inject(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"))
    private void armorhud$sword(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
            float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
            OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        int tool = ToolAnim.kind(item);
        if (tool >= 0) {
            boolean left = (player.getMainArm() == Arm.LEFT) == (hand == Hand.MAIN_HAND);
            ToolAnim.cancelVanilla(matrices, tool, swingProgress, left);
        }
        if (Sword.enabled && hand == Hand.MAIN_HAND && item.isIn(ItemTags.SWORDS)) {
            Sword.apply(matrices);
        }
        int kind = ToolAnim.kind(item);
        if (kind >= 0) {
            boolean leftArm = (player.getMainArm() == Arm.LEFT) == (hand == Hand.MAIN_HAND);
            ToolAnim.apply(matrices, kind, swingProgress, leftArm);
        }
        if (Features.lowShield && item.isOf(Items.SHIELD)) {
            matrices.translate(0f, -0.25f, 0f);
        }
        if (item.isIn(ItemTags.SWORDS)) {
            boolean left = (player.getMainArm() == Arm.LEFT) == (hand == Hand.MAIN_HAND);
            HandGlow.sword(matrices, queue, left);
        }
    }

    // Как в 1.7: меч не опускается после удара, пока ждёт перезарядку.
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float armorhud$noDip(float equipProgress, AbstractClientPlayerEntity player, float tickProgress,
            float pitch, Hand hand, float swingProgress, ItemStack item) {
        if (hand == Hand.MAIN_HAND && item.isIn(ItemTags.SWORDS) && ToolAnim.swing[0] > 0) {
            return 0f;
        }
        return equipProgress;
    }

    @Inject(method = "renderArmHoldingItem", at = @At("TAIL"))
    private void armorhud$armGlow(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
            float equipProgress, float swingProgress, Arm arm, CallbackInfo ci) {
        HandGlow.arm(matrices, queue, arm);
    }

    // Подменяем только то, что рисуется: настоящий предмет не меняется.
    @ModifyArg(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"), index = 1)
    private ItemStack armorhud$model(ItemStack item) {
        return Models.apply(item);
    }
}
