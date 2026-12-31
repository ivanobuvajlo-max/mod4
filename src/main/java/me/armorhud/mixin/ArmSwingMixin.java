package me.armorhud.mixin;

import me.armorhud.ToolAnim;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Свой взмах и блок на руке модели своего игрока (вид F5). Броня повторяет ту же позу. */
@Mixin(BipedEntityModel.class)
public class ArmSwingMixin {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;

    @Unique
    private final float[] armorhud$pose = new float[3];

    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"))
    private void armorhud$swing(BipedEntityRenderState state, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!ToolAnim.thirdPerson || client.player == null || !(state instanceof PlayerEntityRenderState own)
                || own.id != client.player.getId() || !client.player.getMainHandStack().isIn(ItemTags.SWORDS)) {
            return;
        }
        boolean left = state.mainArm == Arm.LEFT;
        ModelPart arm = left ? leftArm : rightArm;
        float side = left ? -1f : 1f;
        if (ToolAnim.swing[0] > 1) {
            float s = state.preferredArm == state.mainArm ? state.handSwingProgress : 0f;
            float weight = ToolAnim.armPose(ToolAnim.thirdPersonTime(s), armorhud$pose);
            arm.pitch += (armorhud$pose[0] - arm.pitch) * weight;
            arm.yaw += (armorhud$pose[1] * side - arm.yaw) * weight;
            arm.roll += (armorhud$pose[2] * side - arm.roll) * weight;
            // Свободная рука чуть отводится назад для равновесия.
            ModelPart other = left ? rightArm : leftArm;
            other.pitch += 0.25f * weight;
            other.roll += 0.08f * side * weight;
        }
        float block = ToolAnim.blockAmount();
        if (block > 0.01f) {
            arm.pitch += (-0.95f - 0.25f * ToolAnim.bounce() - arm.pitch) * block;
            arm.yaw += (-0.52f * side - arm.yaw) * block;
            arm.roll += (0f - arm.roll) * block;
        }
    }
}
