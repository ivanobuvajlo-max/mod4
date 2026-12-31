package me.armorhud.mixin;

import me.armorhud.FreezableAnimator;
import me.armorhud.WorldBoost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Пока рядом нет жидкостей и огня, их кадры не переключаются и не загружаются в атлас. */
@Mixin(targets = "net.minecraft.client.texture.SpriteContents$Animator")
public class AnimatorMixin implements FreezableAnimator {
    @Shadow
    private boolean changedFrame;
    @Unique
    private boolean armorhud$freezable;

    @Override
    public void armorhud$markFreezable() {
        armorhud$freezable = true;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void armorhud$freeze(CallbackInfo ci) {
        if (armorhud$freezable && WorldBoost.freezeFluids) {
            changedFrame = false;
            ci.cancel();
        }
    }
}
