package me.armorhud.mixin;

import org.spongepowered.asm.mixin.Unique;
import me.armorhud.PlayerGlow;
import net.minecraft.client.gl.ShaderLoader;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Пока PlayerGlow включён, ванильный шейдер контура заменяется мягким свечением. */
@Mixin(ShaderLoader.class)
public class OutlineShaderMixin {
    @Unique private static final Identifier ENTITY_OUTLINE = Identifier.ofVanilla("entity_outline");
    @Unique private static int armorhud$key = -1;
    @Unique private static Identifier armorhud$cached;

    @ModifyVariable(method = "loadPostEffect(Lnet/minecraft/util/Identifier;Ljava/util/Set;)Lnet/minecraft/client/gl/PostEffectProcessor;",
        at = @At("HEAD"), argsOnly = true)
    private Identifier armorhud$glowShader(Identifier id) {
        if (PlayerGlow.mode == 0 || me.armorhud.Ultra.enabled || !ENTITY_OUTLINE.equals(id)) {
            return id;
        }
        int power = Math.max(0, Math.min(4, (PlayerGlow.intensity - 40) / 32));
        int key = PlayerGlow.thickness * 8 + power;
        if (key != armorhud$key) { // Identifier пересоздаётся только при смене настроек
            armorhud$key = key;
            armorhud$cached = Identifier.of("armorhud", "glow_" + PlayerGlow.thickness + "_" + power);
        }
        return armorhud$cached;
    }
}
