package me.armorhud.mixin;

import me.armorhud.EquipmentColorizer;
import net.minecraft.client.model.Model;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.equipment.EquipmentModel;
import net.minecraft.client.render.entity.equipment.EquipmentRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.EquipmentAsset;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Надетая броня и элитры: подменяет текстуру слоя и убирает двойное умножение на краситель. */
@Mixin(EquipmentRenderer.class)
public class EquipmentRenderTintMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/render/entity/equipment/EquipmentModel$LayerType;Lnet/minecraft/registry/RegistryKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/util/Identifier;II)V";

    @Inject(method = RENDER, at = @At("HEAD"), require = 0)
    private void armorhud$wornStart(EquipmentModel.LayerType layerType, RegistryKey<EquipmentAsset> asset,
            Model<?> model, Object state, ItemStack stack, MatrixStack matrices,
            OrderedRenderCommandQueue queue, int light, Identifier playerTexture, int outlineColor, int overlay,
            CallbackInfo ci) {
        EquipmentColorizer.beginWorn(stack);
    }

    @Inject(method = RENDER, at = @At("RETURN"), require = 0)
    private void armorhud$wornEnd(EquipmentModel.LayerType layerType, RegistryKey<EquipmentAsset> asset,
            Model<?> model, Object state, ItemStack stack, MatrixStack matrices,
            OrderedRenderCommandQueue queue, int light, Identifier playerTexture, int outlineColor, int overlay,
            CallbackInfo ci) {
        EquipmentColorizer.endWorn();
    }

    @Redirect(method = RENDER, require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/RenderLayers;armorCutoutNoCull(Lnet/minecraft/util/Identifier;)Lnet/minecraft/client/render/RenderLayer;"))
    private RenderLayer armorhud$wornTexture(Identifier original) {
        return RenderLayers.armorCutoutNoCull(EquipmentColorizer.wornTexture(original));
    }

    @ModifyArgs(method = RENDER, require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/command/RenderCommandQueue;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IIILnet/minecraft/client/texture/Sprite;ILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)V"))
    private void armorhud$wornColor(Args args) {
        if (EquipmentColorizer.wornTinted()) {
            args.set(6, -1);
        }
    }
}
