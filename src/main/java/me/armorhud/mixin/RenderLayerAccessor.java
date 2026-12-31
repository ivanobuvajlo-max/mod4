package me.armorhud.mixin;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** RenderLayer.of закрыт пакетом, а небу нужен слой со своим пайплайном. */
@Mixin(RenderLayer.class)
public interface RenderLayerAccessor {
    @Invoker("of")
    static RenderLayer armorhud$of(String name, RenderSetup setup) {
        throw new AssertionError();
    }
}
