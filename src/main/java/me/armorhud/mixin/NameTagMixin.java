package me.armorhud.mixin;

import me.armorhud.HudTweaks;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class NameTagMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void armorhud$health(Entity entity, CallbackInfoReturnable<Text> cir) {
        cir.setReturnValue(HudTweaks.nametag(entity, cir.getReturnValue()));
    }
}
