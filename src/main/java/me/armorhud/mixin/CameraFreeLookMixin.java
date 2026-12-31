package me.armorhud.mixin;

import me.armorhud.FreeLook;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Подменяет углы камеры на углы свободного обзора. */
@Mixin(Camera.class)
public class CameraFreeLookMixin {
    @ModifyArg(method = "update", index = 0,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"))
    private float armorhud$yaw(float yaw) {
        return FreeLook.active ? FreeLook.yaw : yaw;
    }

    @ModifyArg(method = "update", index = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"))
    private float armorhud$pitch(float pitch) {
        return FreeLook.active ? FreeLook.pitch : pitch;
    }
}
