package me.armorhud.mixin;

import java.util.Optional;
import me.armorhud.Capes;
import me.armorhud.Skins;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Подменяет скин, плащ и рисунок элитр только у своего игрока. */
@Mixin(AbstractClientPlayerEntity.class)
public class CapeMixin {
    @Unique
    private static SkinTextures armorhud$from, armorhud$made;
    @Unique
    private static AssetInfo.TextureAssetInfo armorhud$body, armorhud$cloak;

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void armorhud$cape(CallbackInfoReturnable<SkinTextures> cir) {
        if ((Object) this != MinecraftClient.getInstance().player) {
            return;
        }
        AssetInfo.TextureAssetInfo body = Skins.texture();
        AssetInfo.TextureAssetInfo cape = Capes.cape > 0 ? Capes.texture() : null;
        if (body == null && cape == null) {
            return;
        }
        // getSkin вызывается много раз за кадр: новый объект только после изменения.
        SkinTextures original = cir.getReturnValue();
        if (original != armorhud$from || body != armorhud$body || cape != armorhud$cloak) {
            armorhud$from = original;
            armorhud$body = body;
            armorhud$cloak = cape;
            Optional<AssetInfo.TextureAssetInfo> cloak = Optional.ofNullable(cape);
            armorhud$made = original.withOverride(
                SkinTextures.SkinOverride.create(Optional.ofNullable(body), cloak, cloak, Optional.empty()));
        }
        cir.setReturnValue(armorhud$made);
    }
}
