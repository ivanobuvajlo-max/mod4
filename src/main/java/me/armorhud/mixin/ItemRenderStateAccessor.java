package me.armorhud.mixin;

import net.minecraft.client.render.item.ItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemRenderState.class)
public interface ItemRenderStateAccessor {
    @Accessor("layerCount")
    int lumen$getLayerCount();

    @Accessor("layers")
    ItemRenderState.LayerRenderState[] lumen$getLayers();
}
