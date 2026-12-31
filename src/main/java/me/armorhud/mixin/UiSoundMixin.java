package me.armorhud.mixin;

import me.armorhud.UiSounds;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Заменяет ванильный клик кнопок мягким стеклянным звуком. */
@Mixin(ClickableWidget.class)
public class UiSoundMixin {
    @Inject(method = "playDownSound", at = @At("HEAD"), cancellable = true)
    private void armorhud$click(SoundManager soundManager, CallbackInfo ci) {
        if (UiSounds.enabled) {
            UiSounds.click();
            ci.cancel();
        }
    }
}
