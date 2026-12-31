package me.armorhud.mixin;

import me.armorhud.Features;
import me.armorhud.RenderBoost;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Опускает огонь перед глазами, чтобы он меньше закрывал обзор. */
@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
    private static void armorhud$fireStart(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite,
            CallbackInfo ci) {
        matrices.push();
        if (RenderBoost.simpleFire) {
            // Ваниль занимает нижние ~79% экрана; сдвиг убирает 70% видимого пламени.
            matrices.translate(0f, -0.385f, 0f);
        } else if (Features.lowFire) {
            matrices.translate(0f, -0.3f, 0f);
        }
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void armorhud$fireEnd(MatrixStack matrices, VertexConsumerProvider consumers, Sprite sprite,
            CallbackInfo ci) {
        matrices.pop();
    }

    @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true)
    private static void armorhud$noWater(CallbackInfo ci) {
        if (RenderBoost.simpleFire) {
            ci.cancel();
        }
    }
}
