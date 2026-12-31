package me.armorhud.mixin;

import me.armorhud.SmoothUi;
import me.armorhud.render.AnimationEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Дорисовывает закрывающийся Tab после отпускания клавиши. */
@Mixin(InGameHud.class)
public class TabCloseMixin {
    @Shadow
    @Final
    private PlayerListHud playerListHud;

    @Inject(method = "renderPlayerList", at = @At("TAIL"))
    private void armorhud$close(DrawContext context, RenderTickCounter counter, CallbackInfo ci) {
        boolean open = SmoothUi.tabDrawn;
        SmoothUi.tabShown = SmoothUi.tab
            ? AnimationEngine.smooth(SmoothUi.tabShown, open ? 1f : 0f, 18f, AnimationEngine.delta()) : 0f;
        MinecraftClient client = MinecraftClient.getInstance();
        if (!open && SmoothUi.tabShown > 0.03f && client.world != null) {
            Scoreboard scoreboard = client.world.getScoreboard();
            context.createNewRootLayer();
            playerListHud.render(context, context.getScaledWindowWidth(), scoreboard,
                scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.LIST));
        }
        SmoothUi.tabDrawn = false;
    }
}
