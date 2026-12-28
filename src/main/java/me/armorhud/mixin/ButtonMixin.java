package me.armorhud.mixin;

import me.armorhud.Widgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PressableWidget.class)
public class ButtonMixin {
    @Unique private long armorhud$last;
    @Unique private float armorhud$hover;
    @Unique private float armorhud$appear;

    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
    private void armorhud$button(DrawContext context, CallbackInfo ci) {
        if (!Widgets.active()) {
            return;
        }
        ClickableWidget w = (ClickableWidget) (Object) this;
        long now = System.nanoTime();
        float seconds = (now - armorhud$last) / 1_000_000_000f;
        // Виджет давно не рисовался: экран открыт заново, анимация сначала.
        if (seconds > 0.3f) {
            armorhud$appear = 0;
            seconds = 0.016f;
        }
        armorhud$last = now;
        armorhud$appear = Math.min(1f, armorhud$appear + seconds * 5f);
        armorhud$hover = Widgets.ease(armorhud$hover, w.isSelected(), seconds);
        Widgets.button(context, w, armorhud$appear, armorhud$hover);
        ci.cancel();
    }
}
