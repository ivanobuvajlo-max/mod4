package me.armorhud.mixin;

import me.armorhud.Widgets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.SliderWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SliderWidget.class)
public class SliderMixin {
    @Shadow protected double value;
    @Unique private long armorhud$last;
    @Unique private float armorhud$hover;
    @Unique private float armorhud$appear;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void armorhud$slider(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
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
        Widgets.slider(context, w, value, armorhud$appear, armorhud$hover);
        context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, w.getMessage(),
            w.getX() + w.getWidth() / 2, w.getY() + (w.getHeight() - 8) / 2 - 1, 0xFFFFFFFF);
        ci.cancel();
    }
}
