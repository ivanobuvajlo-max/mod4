package me.armorhud.mixin;

import net.minecraft.client.font.TextRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Доступ к источнику глифов игрового TextRenderer — на нём строится плавный шрифт. */
@Mixin(TextRenderer.class)
public interface TextRendererAccessor {
    @Accessor("fonts")
    TextRenderer.GlyphsProvider lumen$fonts();
}
