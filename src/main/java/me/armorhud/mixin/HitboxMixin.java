package me.armorhud.mixin;

import me.armorhud.Hitboxes;
import net.minecraft.client.render.debug.EntityHitboxDebugRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityHitboxDebugRenderer.class)
public class HitboxMixin {
    @Inject(method = "drawHitbox(Lnet/minecraft/entity/Entity;FZ)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void armorhud$replace(Entity entity, float tickProgress, boolean inLocalServer, CallbackInfo ci) {
        if (Hitboxes.enabled) {
            if (!inLocalServer) {
                Hitboxes.seen(entity);
            }
            ci.cancel();
        }
    }
}
