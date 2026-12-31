package me.armorhud.mixin;

import me.armorhud.FreeLook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Во время свободного обзора поворот мыши не меняет направление игрока. */
@Mixin(Entity.class)
public class FreeLookMixin {
    // При зуме обзор замедляется вместе с приближением.
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "changeLookDirection", at = @At("HEAD"),
        argsOnly = true, ordinal = 0)
    private double armorhud$zoomX(double dx) {
        return (Object) this == MinecraftClient.getInstance().player ? dx * me.armorhud.Zoom.sensitivity() : dx;
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "changeLookDirection", at = @At("HEAD"),
        argsOnly = true, ordinal = 1)
    private double armorhud$zoomY(double dy) {
        return (Object) this == MinecraftClient.getInstance().player ? dy * me.armorhud.Zoom.sensitivity() : dy;
    }

    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void armorhud$freeLook(double dx, double dy, CallbackInfo ci) {
        if (FreeLook.active && (Object) this == MinecraftClient.getInstance().player) {
            FreeLook.turn(dx, dy);
            ci.cancel();
        }
    }
}
