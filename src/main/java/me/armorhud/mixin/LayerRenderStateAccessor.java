package me.armorhud.mixin;

import java.util.List;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.model.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.render.item.ItemRenderState$LayerRenderState")
public interface LayerRenderStateAccessor {
    @Accessor("quads")
    List<BakedQuad> lumen$getQuads();

    @Accessor("renderLayer")
    RenderLayer lumen$getRenderLayer();

    @Accessor("renderLayer")
    void lumen$setRenderLayer(RenderLayer layer);

    @Accessor("tints")
    int[] lumen$getTints();
}
