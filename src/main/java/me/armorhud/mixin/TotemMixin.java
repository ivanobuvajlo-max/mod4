package me.armorhud.mixin;

import me.armorhud.TotemAnim;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.random.Random;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Тотем: свой размер, скорость и вращение. Анимация идёт по «виртуальному» таймеру из 40 тиков. */
@Mixin(InGameOverlayRenderer.class)
public class TotemMixin {
    @Shadow
    private int floatingItemTimer;

    @Unique
    private int armorhud$total = 40;
    @Unique
    private float armorhud$time;

    @Inject(method = "setFloatingItem", at = @At("TAIL"))
    private void armorhud$start(ItemStack stack, Random random, CallbackInfo ci) {
        armorhud$total = Math.round(4000f / TotemAnim.speed);
        floatingItemTimer = armorhud$total;
    }

    @ModifyVariable(method = "renderFloatingItem", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float armorhud$clock(float tickProgress) {
        armorhud$time = Math.max(0f, (armorhud$total - floatingItemTimer + tickProgress) * TotemAnim.speed / 100f);
        return armorhud$time - (int) armorhud$time;
    }

    @Redirect(method = "renderFloatingItem", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/gui/hud/InGameOverlayRenderer;floatingItemTimer:I"))
    private int armorhud$timer(InGameOverlayRenderer self) {
        return floatingItemTimer <= 0 ? 0 : Math.max(0, 40 - (int) armorhud$time);
    }

    @Inject(method = "renderFloatingItem", at = @At("HEAD"))
    private void armorhud$push(MatrixStack matrices, float tickProgress, OrderedRenderCommandQueue queue,
            CallbackInfo ci) {
        matrices.push();
        // Последняя четверть: предмет плавно уменьшается и исчезает.
        float left = Math.max(0f, Math.min(1f, (40f - armorhud$time) / 10f));
        float scale = TotemAnim.scale / 100f * left * (2f - left);
        matrices.scale(scale, scale, 1f);
    }

    @Inject(method = "renderFloatingItem", at = @At("RETURN"))
    private void armorhud$pop(MatrixStack matrices, float tickProgress, OrderedRenderCommandQueue queue,
            CallbackInfo ci) {
        matrices.pop();
    }

    @ModifyArg(method = "renderFloatingItem", index = 0, at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/util/math/RotationAxis;rotationDegrees(F)Lorg/joml/Quaternionf;"))
    private float armorhud$spin(float degrees) {
        return degrees * TotemAnim.spin / 100f;
    }
}
