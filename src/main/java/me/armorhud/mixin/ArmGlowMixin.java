package me.armorhud.mixin;

import me.armorhud.HandGlow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.ModelWithArms;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Контур своих рук от третьего лица, в том числе пустых. */
@Mixin(HeldItemFeatureRenderer.class)
public class ArmGlowMixin {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/ArmedEntityRenderState;FF)V",
        at = @At("HEAD"))
    private void armorhud$arms(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
            ArmedEntityRenderState state, float limbAngle, float limbDistance, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!HandGlow.enabled || client.player == null || !(state instanceof PlayerEntityRenderState own)
                || own.id != client.player.getId() || own.invisible) {
            return;
        }
        Object model = ((FeatureRenderer<?, ?>) (Object) this).getContextModel();
        if (model instanceof ModelWithArms arms) {
            for (int i = 0; i < 2; i++) {
                Arm arm = i == 0 ? Arm.RIGHT : Arm.LEFT;
                matrices.push();
                arms.setArmAngle(state, arm, matrices);
                HandGlow.thirdPersonArm(matrices, queue, arm);
                matrices.pop();
            }
        }
    }
}
