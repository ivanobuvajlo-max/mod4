package me.armorhud.mixin;

import me.armorhud.SmoothUi;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Прозрачность для ванильной отрисовки (нужна плавному Tab): все вызовы сходятся в эти три метода. */
@Mixin(DrawContext.class)
public class DrawFadeMixin {
    @ModifyVariable(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)V",
        at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int armorhud$text(int color) {
        return SmoothUi.fade(color);
    }

    @ModifyVariable(method = "fill(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/client/texture/TextureSetup;IIIIILjava/lang/Integer;)V",
        at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int armorhud$fill(int color) {
        return SmoothUi.fade(color);
    }

    @ModifyVariable(method = "drawTexturedQuad(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/blaze3d/textures/GpuTextureView;Lnet/minecraft/client/gl/GpuSampler;IIIIFFFFI)V",
        at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int armorhud$texture(int color) {
        return SmoothUi.fade(color);
    }
}
