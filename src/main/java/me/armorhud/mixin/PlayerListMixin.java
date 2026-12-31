package me.armorhud.mixin;

import me.armorhud.SmoothUi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tab: масштаб 0.94 → 1.0 и прозрачность. */
@Mixin(PlayerListHud.class)
public class PlayerListMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void armorhud$start(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective,
            CallbackInfo ci) {
        SmoothUi.tabDrawn = true;
        context.getMatrices().pushMatrix();
        if (SmoothUi.tab) {
            float p = Math.max(0.05f, SmoothUi.tabShown);
            float scale = 0.94f + 0.06f * p;
            context.getMatrices().translate(width / 2f, 10f);
            context.getMatrices().scale(scale, scale);
            context.getMatrices().translate(-width / 2f, -10f);
            SmoothUi.alpha = p;
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void armorhud$end(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective,
            CallbackInfo ci) {
        context.getMatrices().popMatrix();
        SmoothUi.alpha = 1f;
    }
}
