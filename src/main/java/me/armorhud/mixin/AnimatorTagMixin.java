package me.armorhud.mixin;

import me.armorhud.FreezableAnimator;
import net.minecraft.client.texture.SpriteContents;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Помечает анимации воды, лавы и огня при создании атласа. */
@Mixin(SpriteContents.class)
public class AnimatorTagMixin {
    @Shadow
    @Final
    private Identifier id;

    @Inject(method = "createAnimator", at = @At("RETURN"))
    private void armorhud$tag(CallbackInfoReturnable<?> cir) {
        String path = id.getPath();
        if ((path.startsWith("block/water_") || path.startsWith("block/lava_") || path.startsWith("block/fire_")
                || path.startsWith("block/soul_fire_") || path.endsWith("campfire_fire"))
                && (Object) cir.getReturnValue() instanceof FreezableAnimator animator) {
            animator.armorhud$markFreezable();
        }
    }
}
