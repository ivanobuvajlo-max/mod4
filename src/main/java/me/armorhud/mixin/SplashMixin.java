package me.armorhud.mixin;

import me.armorhud.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Экран загрузки в белом стекле. Без текста: шрифты в это время ещё не готовы. */
@Mixin(SplashOverlay.class)
public class SplashMixin {
    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;

    @Inject(method = "render", at = @At("TAIL"))
    private void armorhud$splash(DrawContext c, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        float fade = reloadCompleteTime < 0 ? 1f
            : Math.max(0f, 1f - (Util.getMeasuringTimeMs() - reloadCompleteTime) / 900f);
        if (fade <= 0.02f) {
            return;
        }
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        int a = (int) (255 * fade) << 24;
        c.createNewRootLayer();
        c.fillGradient(0, 0, w, h, a | 0xB4C8DF, a | 0x4A5D76);
        if (fade < 0.6f) {
            return;
        }
        int x = w / 2 - 90, y = h / 2 - 32;
        Ui.glass(c, x, y, 180, 64, 16, 0xFFFFFF, 0.5f);
        double time = Util.getMeasuringTimeMs() / 220.0;
        for (int i = 0; i < 3; i++) {
            int jump = (int) Math.round(Math.max(0, Math.sin(time - i * 0.8)) * 7);
            Ui.round(c, w / 2 - 17 + i * 13, y + 23 - jump, 8, 8, 4, 0xFFFFFFFF);
        }
        Ui.round(c, x + 16, y + 44, 148, 6, 3, 0x50304058);
        int done = Math.max(6, Math.round(148 * Math.min(1f, progress)));
        Ui.round(c, x + 16, y + 44, done, 6, 3, 0xF0FFFFFF);
    }
}
