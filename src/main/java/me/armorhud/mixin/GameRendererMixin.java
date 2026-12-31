package me.armorhud.mixin;

import me.armorhud.Features;
import me.armorhud.Polish;
import org.joml.Matrix4f;
import me.armorhud.Zoom;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void armorhud$noTilt(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        me.armorhud.Ambience.tilt(matrices);
        me.armorhud.HitFx.punch(matrices);
        if (Features.noHurtTilt) ci.cancel();
    }

    // Растяг экрана: меняем только проекцию, разрешение остаётся прежним.
    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"))
    private void armorhud$stretch(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        Polish.stretch(cir.getReturnValue());
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void armorhud$zoom(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (changingFov) {
            float fov = Zoom.apply(cir.getReturnValue());
            me.armorhud.Reflections.fov = fov;
            cir.setReturnValue(fov);
        }
    }
}
