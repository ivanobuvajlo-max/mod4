package me.armorhud.mixin;

import me.armorhud.Style;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Цвет и толщина рамки выделенного блока. */
@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    @ModifyVariable(method = "drawBlockOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int armorhud$outlineColor(int color) {
        return Style.outline(color);
    }

    @ModifyVariable(method = "drawBlockOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float armorhud$outlineWidth(float width) {
        return width * Style.outlineWidth;
    }
}
